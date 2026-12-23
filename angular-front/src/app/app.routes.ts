import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { Login } from './pages/login';
import { ClientCredits } from './pages/client-credits';
import { AdvisorCredits } from './pages/advisor-credits';
import { loggedIn, withRole } from './guards';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'accounts', component: Accounts, canActivate: [loggedIn] },
  { path: 'credits', component: ClientCredits, canActivate: [withRole('CLIENT')] },
  { path: 'advisor', component: AdvisorCredits, canActivate: [withRole('ADVISOR')] },
  { path: 'ebank-bot', component: BotUi, canActivate: [loggedIn] },
  { path: '**', redirectTo: 'accounts' }
];
