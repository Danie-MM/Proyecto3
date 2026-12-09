import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EditarExtravioComponent } from './editar-extravio.component';

import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

describe('EditarExtravioComponent', () => {
  let component: EditarExtravioComponent;
  let fixture: ComponentFixture<EditarExtravioComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EditarExtravioComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    })
    .compileComponents();
    
    fixture = TestBed.createComponent(EditarExtravioComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
