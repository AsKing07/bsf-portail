import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { FooterComponent } from './layout/footer.component';
import { ProductBarComponent } from './layout/product-bar.component';
import { RoleBannerComponent } from './layout/role-banner.component';

@Component({
  imports: [RouterOutlet, ProductBarComponent, RoleBannerComponent, FooterComponent],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {}
