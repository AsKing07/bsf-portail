import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Footer } from '@core/layout/footer/footer';
import { ProductBar } from '@core/layout/product-bar/product-bar';
import { RoleBanner } from '@core/layout/role-banner/role-banner';

@Component({
  imports: [RouterOutlet, ProductBar, RoleBanner, Footer],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {}
