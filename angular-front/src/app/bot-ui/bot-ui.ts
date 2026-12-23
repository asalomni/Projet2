import {Component, inject} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {HttpClient} from '@angular/common/http';
import {Observable} from 'rxjs';
import {AsyncPipe} from '@angular/common';
import {MarkdownComponent} from 'ngx-markdown';
import {LoadingService} from '../services/loading';
import {AGENT} from '../config';

@Component({
  imports: [
    FormsModule,
    AsyncPipe,
    MarkdownComponent,
  ],
  selector: 'app-bot-ui',
  styleUrl: './bot-ui.css',
  templateUrl: './bot-ui.html',
})
export class BotUi {
  query = '';
  http = inject(HttpClient);
  response$!: Observable<string>;
  public loadingService = inject(LoadingService);

  protected askAgent() {
    this.response$ = this.http.get(`${AGENT}/chat`, {params: {query: this.query}, responseType: 'text'});
  }
}
