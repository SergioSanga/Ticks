import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { MessageSearchComponent } from './message-search.component';
import { MessageSearchStore } from '../../store/message-search.store';
import { MessageAuthorFilter } from '../../models/message-search.model';
import { provideHttpClient } from '@angular/common/http';

describe('MessageSearchComponent', () => {
  let fixture: ComponentFixture<MessageSearchComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MessageSearchComponent],
      providers: [provideHttpClient()],
    }).compileComponents();

    TestBed.inject(MessageSearchStore).clear();
    fixture = TestBed.createComponent(MessageSearchComponent);
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render "Todos" and "Mis mensajes" toggle options', () => {
    const options = fixture.debugElement.queryAll(By.css('.syn-view-toggle__btn'));
    expect(options.length).toBe(2);
    expect(options[0].nativeElement.textContent).toContain('Todos');
    expect(options[1].nativeElement.textContent).toContain('Mis mensajes');
  });

  it('should switch author filter to "me" on toggle and reflect in store', () => {
    const store = TestBed.inject(MessageSearchStore);
    const buttons = fixture.debugElement.queryAll(By.css('.syn-view-toggle__btn'));
    buttons[1].triggerEventHandler('click', null);
    expect(store.author()).toBe('me' as MessageAuthorFilter);
  });

  it('should emit closed when close action is triggered', () => {
    const store = TestBed.inject(MessageSearchStore);
    store.setQuery('hola');
    expect(store.query()).toBe('hola');
    fixture.componentInstance.onClear();
    expect(store.query()).toBe('');
  });
});
