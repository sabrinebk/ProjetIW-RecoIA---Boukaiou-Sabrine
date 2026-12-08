import { CommonModule } from '@angular/common';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

type UserRole = 'admin' | 'student';
type PageName = 'home' | 'login' | 'register' | 'dashboard' | 'catalog' | 'detail' | 'recommendations' | 'favorites' | 'profile' | 'admin-books' | 'admin-import' | 'admin-analytics';

interface Book {
  bookId: number;
  title: string;
  isbn?: string;
  description?: string;
  publicationYear?: number;
  pageCount?: number;
  language?: string;
  coverUrl?: string;
  previewUrl?: string;
  authors?: Array<{ name: string } | string>;
  categories?: Array<{ name: string } | string>;
  averageRating?: number;
  [key: string]: any;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  private readonly http = inject(HttpClient);
  private readonly api = 'http://localhost:8080';
  private token = this.readToken();

  readonly page = signal<PageName>('home');
  readonly role = signal<UserRole>('student');
  readonly userName = signal('Lecteur');
  readonly books = signal<Book[]>([]);
  readonly recommendations = signal<any[]>([]);
  readonly selected = signal<Book | null>(null);
  readonly favorites = signal<number[]>([]);
  readonly notice = signal('');
  readonly loading = signal(false);
  readonly categories = computed(() => [...new Set(this.books().flatMap(b => this.cats(b).split(', ').filter(Boolean)))].sort());

  firstName = '';
  lastName = '';
  email = '';
  password = '';
  studyTrack = '';
  language = 'Français';
  interests: string[] = [];
  search = '';
  category = 'Toutes';
  editingId: number | null = null;
  importFile: File | null = null;
  coverPreview = '';

  bookForm = this.emptyBookForm();

  constructor() {
    if (this.token) {
      this.loadCurrentUser();
      this.loadBooks();
    } else {
      this.loadBooks();
    }
  }

  private readToken(): string {
    try { return typeof localStorage !== 'undefined' ? localStorage.getItem('recoia_token') || '' : ''; }
    catch { return ''; }
  }

  private headers(): HttpHeaders {
    return this.token ? new HttpHeaders({ Authorization: 'Bearer ' + this.token }) : new HttpHeaders();
  }

  private emptyBookForm() {
    return { title: '', isbn: '', authors: '', categories: '', publicationYear: new Date().getFullYear(), pageCount: 1, language: 'Français', coverUrl: '', description: '' };
  }

  private messageFromError(error: any): string {
    return error?.error?.message || error?.error?.detail || error?.message || 'Une erreur est survenue. Vérifiez que les microservices et l’API Gateway sont démarrés.';
  }

  go(page: string): void {
    this.page.set(page as PageName);
    this.notice.set('');
    if (page === 'catalog' || page === 'admin-books' || page === 'home') this.loadBooks();
    if (page === 'recommendations') this.loadRecommendations();
    if (page === 'favorites') this.loadFavorites();
  }

  login(): void {
    if (!this.email || !this.password) { this.notice.set('Veuillez saisir votre e-mail et votre mot de passe.'); return; }
    this.loading.set(true);
    this.http.post<any>(this.api + '/api/users/login', { email: this.email, password: this.password }).subscribe({
      next: response => {
        this.token = response.accessToken || '';
        if (this.token && typeof localStorage !== 'undefined') localStorage.setItem('recoia_token', this.token);
        this.role.set(String(response.role || 'STUDENT').toUpperCase() === 'ADMIN' ? 'admin' : 'student');
        this.userName.set(this.email.split('@')[0]);
        this.loading.set(false);
        this.loadCurrentUser();
        this.loadBooks();
        this.go('dashboard');
      },
      error: error => { this.loading.set(false); this.notice.set(this.messageFromError(error)); }
    });
  }

  register(): void {
    if (!this.firstName || !this.lastName || !this.email || this.password.length < 8) {
      this.notice.set('Complétez les champs obligatoires. Le mot de passe doit contenir au moins 8 caractères.'); return;
    }
    this.loading.set(true);
    this.http.post<any>(this.api + '/api/users/register', {
      firstName: this.firstName, lastName: this.lastName, email: this.email, password: this.password,
      studyTrack: this.studyTrack, preferredLanguage: this.language, interests: this.interests
    }).subscribe({
      next: () => { this.loading.set(false); this.notice.set('Compte créé. Vous pouvez maintenant vous connecter.'); this.page.set('login'); },
      error: error => { this.loading.set(false); this.notice.set(this.messageFromError(error)); }
    });
  }

  logout(): void {
    this.token = '';
    if (typeof localStorage !== 'undefined') localStorage.removeItem('recoia_token');
    this.role.set('student');
    this.userName.set('Lecteur');
    this.favorites.set([]);
    this.recommendations.set([]);
    this.page.set('home');
  }

  private loadCurrentUser(): void {
    if (!this.token) return;
    this.http.get<any>(this.api + '/api/users/me', { headers: this.headers() }).subscribe({
      next: user => {
        this.userName.set([user.firstName, user.lastName].filter(Boolean).join(' ') || user.email || 'Lecteur');
        this.firstName = user.firstName || '';
        this.lastName = user.lastName || '';
        this.email = user.email || this.email;
        this.studyTrack = user.studyTrack || '';
        this.language = user.preferredLanguage || 'Français';
        this.interests = user.interests || [];
        this.role.set(String(user.role || 'STUDENT').toUpperCase() === 'ADMIN' ? 'admin' : 'student');
      },
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  loadBooks(): void {
    this.http.get<any>(this.api + '/api/books?page=0&size=100&sortBy=createdAt&direction=DESC').subscribe({
      next: response => this.books.set(Array.isArray(response) ? response : response?.content || []),
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  loadRecommendations(): void {
    if (!this.token) { this.notice.set('Connectez-vous pour consulter vos recommandations personnalisées.'); return; }
    this.http.post<any>(this.api + '/api/v1/recommendations', { limit: 20 }, { headers: this.headers() }).subscribe({
      next: response => this.recommendations.set(response?.recommendations || []),
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  loadFavorites(): void {
    if (!this.token) return;
    this.http.get<any[]>(this.api + '/api/interactions/favorites', { headers: this.headers() }).subscribe({
      next: rows => this.favorites.set((rows || []).map(row => Number(row.bookId))),
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  filteredBooks(): Book[] {
    const q = this.search.trim().toLowerCase();
    return this.books().filter(book => {
      const matchesText = !q || [book.title, this.authors(book), book.isbn || ''].join(' ').toLowerCase().includes(q);
      const matchesCategory = this.category === 'Toutes' || this.cats(book).toLowerCase().includes(this.category.toLowerCase());
      return matchesText && matchesCategory;
    });
  }

  authors(book: any): string {
    const value = book?.authors || book?.authorNames || [];
    return Array.isArray(value) ? value.map((a: any) => typeof a === 'string' ? a : a?.name).filter(Boolean).join(', ') : String(value || 'Auteur inconnu');
  }

  cats(book: any): string {
    const value = book?.categories || book?.categoryNames || [];
    return Array.isArray(value) ? value.map((c: any) => typeof c === 'string' ? c : c?.name).filter(Boolean).join(', ') : String(value || 'Général');
  }

  getCover(book: any): string {
    return book?.coverUrl || 'https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=500&auto=format&fit=crop';
  }

  openBook(book: Book): void {
    this.selected.set(book);
    this.page.set('detail');
    if (this.token && book?.bookId) {
      this.http.post(this.api + '/api/interactions/views', { bookId: book.bookId }, { headers: this.headers() }).subscribe({ error: () => {} });
    }
  }

  addFavorite(book: Book): void {
    if (!this.token) { this.notice.set('Connectez-vous pour enregistrer vos favoris.'); return; }
    this.http.post(this.api + '/api/interactions/favorites', { bookId: book.bookId }, { headers: this.headers() }).subscribe({
      next: () => { this.favorites.update(ids => ids.includes(book.bookId) ? ids : [...ids, book.bookId]); this.notice.set('Livre ajouté à vos favoris.'); },
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  rate(book: Book, stars: number): void {
    if (!this.token) { this.notice.set('Connectez-vous pour noter ce livre.'); return; }
    this.http.post(this.api + '/api/interactions/ratings', { bookId: book.bookId, stars }, { headers: this.headers() }).subscribe({
      next: () => this.notice.set('Votre note a été enregistrée.'),
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  feedback(item: any, verdict: 'ACCEPTED' | 'REJECTED'): void {
    if (!this.token) { this.notice.set('Connectez-vous pour envoyer votre avis.'); return; }
    const book = item?.book || item;
    this.http.post(this.api + '/api/interactions/recommendation-feedback', {
      bookId: book?.bookId, recommendationId: item?.recommendationId || null, verdict
    }, { headers: this.headers() }).subscribe({
      next: () => this.notice.set(verdict === 'ACCEPTED' ? 'Merci ! Recommandation acceptée.' : 'Merci, votre préférence a été prise en compte.'),
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  resetBookForm(): void { this.editingId = null; this.bookForm = this.emptyBookForm(); this.coverPreview = ''; }

  editBook(book: Book): void {
    this.editingId = book.bookId;
    this.bookForm = {
      title: book.title || '', isbn: book.isbn || '', authors: this.authors(book),
      categories: this.cats(book), publicationYear: book.publicationYear || new Date().getFullYear(),
      pageCount: book.pageCount || 1, language: book.language || 'Français',
      coverUrl: book.coverUrl || '', description: book.description || ''
    };
    this.coverPreview = book.coverUrl || '';
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  uploadCover(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    if (!file.type.startsWith('image/')) { this.notice.set('Veuillez sélectionner une image.'); return; }
    this.coverPreview = URL.createObjectURL(file);
    this.bookForm.coverUrl = this.coverPreview;
    this.notice.set('Aucun endpoint d’upload de couverture n’est déclaré dans le backend : l’aperçu est local uniquement.');
  }

  saveBook(): void {
    if (!this.bookForm.title.trim()) { this.notice.set('Le titre du livre est obligatoire.'); return; }
    const payload = {
      ...this.bookForm,
      authors: this.bookForm.authors.split(',').map(x => x.trim()).filter(Boolean),
      categories: this.bookForm.categories.split(',').map(x => x.trim()).filter(Boolean)
    };
    const request = this.editingId
      ? this.http.put(this.api + '/api/books/' + this.editingId, payload, { headers: this.headers() })
      : this.http.post(this.api + '/api/books', payload, { headers: this.headers() });
    request.subscribe({
      next: () => { this.notice.set('Livre enregistré.'); this.resetBookForm(); this.loadBooks(); },
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  deleteBook(book: Book): void {
    if (!this.token) { this.notice.set('Connectez-vous en administrateur.'); return; }
    if (!confirm('Supprimer « ' + book.title + ' » ?')) return;
    this.http.delete(this.api + '/api/books/' + book.bookId, { headers: this.headers() }).subscribe({
      next: () => { this.notice.set('Livre supprimé.'); this.loadBooks(); },
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  toggleInterest(category: string): void {
    if (this.interests.includes(category)) this.interests = this.interests.filter(x => x !== category);
    else if (this.interests.length < 5) this.interests = [...this.interests, category];
    else this.notice.set('Vous pouvez choisir au maximum cinq centres d’intérêt.');
  }

  saveProfile(): void {
    if (!this.token) { this.notice.set('Connectez-vous pour modifier votre profil.'); return; }
    this.http.put(this.api + '/api/users/me', {
      firstName: this.firstName, lastName: this.lastName, studyTrack: this.studyTrack,
      preferredLanguage: this.language, interests: this.interests
    }, { headers: this.headers() }).subscribe({
      next: () => this.notice.set('Profil mis à jour.'),
      error: error => this.notice.set(this.messageFromError(error))
    });
  }

  onFile(event: Event): void {
    this.importFile = (event.target as HTMLInputElement).files?.[0] || null;
  }

  importCatalog(): void {
    this.notice.set('Le backend consulté ne déclare pas encore de route d’import CSV/JSON. Cette interface attendra l’ajout de cet endpoint.');
  }

  refreshModel(): void {
    if (!this.token) { this.notice.set('Connectez-vous en administrateur.'); return; }
    this.http.get(this.api + '/api/v1/recommendations/ai-status', { headers: this.headers() }).subscribe({
      next: status => this.notice.set('État du moteur IA récupéré : ' + JSON.stringify(status)),
      error: error => this.notice.set(this.messageFromError(error))
    });
  }
}
