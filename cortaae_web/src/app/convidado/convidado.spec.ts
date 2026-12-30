import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Convidado } from './convidado';

describe('Convidado', () => {
  let component: Convidado;
  let fixture: ComponentFixture<Convidado>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Convidado],
    }).compileComponents();

    fixture = TestBed.createComponent(Convidado);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
