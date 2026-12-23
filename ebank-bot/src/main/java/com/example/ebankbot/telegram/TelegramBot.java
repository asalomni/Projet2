package com.example.ebankbot.telegram;

import com.example.ebankbot.credit.CreditMcpClient;
import org.telegram.telegrambots.meta.api.objects.Message;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.example.ebankbot.agents.EbankAIAgent;
import jakarta.annotation.PostConstruct;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

@Component
@ConditionalOnProperty(name = "telegram.enabled", havingValue = "true")
public class TelegramBot extends TelegramLongPollingBot {
    @Value("${telegram.token}")
    private String telegramBotToken;
    @Value("${telegram.username}")
    private String telegramBotUsername;
    private EbankAIAgent aiAgent;

    @Value("${telegram.allowed-chat-ids:}")
    private List<String> allowedChatIds;
    private final CreditMcpClient credits;
    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();

    private static class Draft {
        BigDecimal amount;
        Integer months;
    }

    public TelegramBot(EbankAIAgent aiAgent, CreditMcpClient credits) {
        this.aiAgent = aiAgent;
        this.credits = credits;
    }
    @PostConstruct
    public void registerTelegramBot(){
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().getChat().isUserChat()) return;
        Message message = update.getMessage();
        long chatId = message.getChatId();
        try {
            String reply = message.hasPhoto() ? describePhoto(chatId, message)
                    : message.hasText() ? answer(chatId, message.getText().trim())
                    : "Please send text or a photo.";
            sendTextMessage(chatId, reply.substring(0, Math.min(reply.length(), 4096)));
        } catch (NumberFormatException e) {
            trySend(chatId, "Please send a valid number.");
        } catch (Exception e) {
            e.printStackTrace();
            trySend(chatId, "Service unavailable. Check /status before trying again.");
        }
    }

    private String answer(long chatId, String text) throws TelegramApiException {
        if (text.startsWith("/link "))
            return credits.call("linkTelegram", Map.of("chatId", chatId, "code", text.substring(6).trim()));
        if (text.equals("/status")) return credits.call("myCreditRequests", Map.of("chatId", chatId));
        if (text.equals("/credit")) { drafts.put(chatId, new Draft()); return "Amount?"; }
        if (text.equals("/cancel")) { drafts.remove(chatId); return "Cancelled. Nothing was saved."; }
        if (text.equals("/id")) return "Your chat ID: " + chatId;

        Draft draft = drafts.get(chatId);
        if (draft == null) {
            if (text.startsWith("/") || !isAllowed(chatId)) return "Commands: /link CODE, /credit, /status, /cancel, /id";
            sendTypingQuestion(chatId);
            return aiAgent.chat("telegram-" + chatId, new Prompt(text));
        }
        if (draft.amount == null) {
            BigDecimal amount = new BigDecimal(text);
            if (amount.signum() <= 0) throw new NumberFormatException();
            draft.amount = amount;
            return "Duration in months?";
        }
        if (draft.months == null) {
            int months = Integer.parseInt(text);
            if (months <= 0) throw new NumberFormatException();
            draft.months = months;
            return "Amount: " + draft.amount + ", duration: " + months + " months. Reply YES to confirm or /cancel.";
        }
        if (!text.equalsIgnoreCase("YES")) return "Reply YES to confirm or /cancel.";
        drafts.remove(chatId);
        return credits.call("submitCredit", Map.of("chatId", chatId, "amount", draft.amount, "months", draft.months));
    }

    private String describePhoto(long chatId, Message message) throws Exception {
        if (!isAllowed(chatId)) return "Not authorized. Send /id to get your chat ID.";
        // Telegram sends the same photo in several sizes: the last one is the largest
        PhotoSize photo = message.getPhoto().get(message.getPhoto().size() - 1);
        GetFile getFile = new GetFile();
        getFile.setFileId(photo.getFileId());
        String path = execute(getFile).getFilePath();
        Media media = Media.builder()
                .id(photo.getFileId())
                .mimeType(MimeTypeUtils.IMAGE_JPEG)
                .data(new UrlResource(new URL("https://api.telegram.org/file/bot" + getBotToken() + "/" + path)))
                .build();
        String caption = message.getCaption() == null ? "What do you see in this image?" : message.getCaption();
        sendTypingQuestion(chatId);
        return aiAgent.chat("telegram-" + chatId,
                new Prompt(UserMessage.builder().text(caption).media(List.of(media)).build()));
    }

    private boolean isAllowed(long chatId) {
        return allowedChatIds.contains(String.valueOf(chatId));
    }

    private void trySend(long chatId, String text) {
        try {
            sendTextMessage(chatId, text);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }
    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}