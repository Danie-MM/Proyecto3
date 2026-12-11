import { ComponentFixture, TestBed } from '@angular/core/testing';

import { DetalleExtravioComponent } from './detalle-extravio.component';

import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

describe('DetalleExtravioComponent', () => {
  let component: DetalleExtravioComponent;
  let fixture: ComponentFixture<DetalleExtravioComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DetalleExtravioComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    })
    .compileComponents();
    
    fixture = TestBed.createComponent(DetalleExtravioComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
