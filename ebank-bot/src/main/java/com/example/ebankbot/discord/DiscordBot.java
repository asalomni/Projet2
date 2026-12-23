package com.example.ebankbot.discord;

import org.springframework.beans.factory.annotation.Value;
import java.util.List;
import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import com.example.ebankbot.agents.EbankAIAgent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@ConditionalOnProperty(name = "discord.enabled", havingValue = "true")
@DiscordController
public class DiscordBot {

    private EbankAIAgent ebankAIAgent;

    @Value("${discord.allowed-user-ids:}")
    private List<String> allowedUserIds;

    public DiscordBot(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @DiscordMapping
    public void perform(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        String userId = event.getAuthor().getId();
        String response = !allowedUserIds.contains(userId)
                ? "Not authorized. Your ID: " + userId
                : ebankAIAgent.chat("discord-" + userId, new Prompt(event.getMessage().getContentRaw()));
        event.getChannel().sendMessage(response.substring(0, Math.min(response.length(), 2000))).queue();
    }
}
