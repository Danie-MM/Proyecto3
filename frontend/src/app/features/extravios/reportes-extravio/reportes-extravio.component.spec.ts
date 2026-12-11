import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ReportesExtravioComponent } from './reportes-extravio.component';

import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

describe('ReportesExtravioComponent', () => {
  let component: ReportesExtravioComponent;
  let fixture: ComponentFixture<ReportesExtravioComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReportesExtravioComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    })
    .compileComponents();
    
    fixture = TestBed.createComponent(ReportesExtravioComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
