import { ComponentFixture, TestBed } from '@angular/core/testing';

import { HistorialAdopcionComponent } from './historial-adopcion.component';

describe('HistorialAdopcionComponent', () => {
  let component: HistorialAdopcionComponent;
  let fixture: ComponentFixture<HistorialAdopcionComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HistorialAdopcionComponent]
    })
    .compileComponents();
    
    fixture = TestBed.createComponent(HistorialAdopcionComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
