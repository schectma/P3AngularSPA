import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';

interface Category { id: number; name: string; }
interface Product { id: number; name: string; listingCount: number; }

const API = '/api';
const NOT_BLANK = Validators.pattern(/.*\S.*/);

@Component({
  selector: 'app-catalog',
  imports: [ReactiveFormsModule],
  templateUrl: './catalog.html',
})
export class Catalog implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder);

  protected readonly categories = signal<Category[]>([]);
  protected readonly products = signal<Product[]>([]);
  protected readonly selectedId = signal<number | null>(null);
  protected readonly editingProductId = signal<number | null>(null);
  protected readonly busy = signal(false);
  protected readonly loadingProducts = signal(false);
  protected readonly productsLoaded = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly selected = computed(
    () => this.categories().find(c => c.id === this.selectedId()) ?? null,
  );
  /** Only true once we know for certain there are no products. */
  protected readonly categoryEmpty = computed(
    () => this.productsLoaded() && this.products().length === 0,
  );

  protected readonly newCategory = this.fb.nonNullable.group({
    name: ['', [Validators.required, NOT_BLANK, Validators.maxLength(50)]],
  });
  protected readonly renameForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, NOT_BLANK, Validators.maxLength(50)]],
  });
  protected readonly productForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, NOT_BLANK]],
    categoryId: [0, [Validators.min(1)]],
  });

  ngOnInit() {
    void this.run(() => this.loadCategories());
  }

  // ---------- categories ----------

  async select(id: number) {
    this.selectedId.set(id);
    this.renameForm.setValue({ name: this.selected()?.name ?? '' });
    this.resetProductForm();
    await this.run(() => this.loadProducts());
  }

  createCategory() {
    if (this.newCategory.invalid) return;
    void this.run(async () => {
      const name = this.newCategory.getRawValue().name.trim();
      await firstValueFrom(this.http.post(`${API}/categories`, { name }));
      this.newCategory.reset();
      await this.loadCategories();
    });
  }

  renameCategory() {
    const id = this.selectedId();
    if (id === null || this.renameForm.invalid) return;
    void this.run(async () => {
      const name = this.renameForm.getRawValue().name.trim();
      await firstValueFrom(this.http.patch(`${API}/categories/${id}`, { name }));
      await this.loadCategories();
    });
  }

  deleteCategory() {
    const category = this.selected();
    if (!category || !confirm(`Delete category "${category.name}"?`)) return;
    void this.run(async () => {
      // Check again: products may have been added since the page loaded.
      if ((await this.fetchProducts(category.id)).length > 0) {
        await this.loadProducts();
        throw new Error('This category still has products. Clear them first.');
      }
      await firstValueFrom(this.http.delete(`${API}/categories/${category.id}`));
      this.selectedId.set(null);
      this.products.set([]);
      await this.loadCategories();
    });
  }

  clearCategory() {
    const category = this.selected();
    if (!category || !confirm(`Delete ALL products in "${category.name}"? This cannot be undone.`)) {
      return;
    }
    void this.run(async () => {
      await firstValueFrom(this.http.delete(`${API}/categories/${category.id}/products`));
      this.resetProductForm();
      await this.loadProducts();
    });
  }

  // ---------- products ----------

  saveProduct() {
    if (this.productForm.invalid) return;
    const id = this.editingProductId();
    const { name, categoryId } = this.productForm.getRawValue();
    const body = { name: name.trim(), categoryId };
    void this.run(async () => {
      await firstValueFrom(
        id === null
          ? this.http.post(`${API}/products`, body, { params: { categoryId } })
          : this.http.patch(`${API}/products/${id}`, body),
      );
      this.resetProductForm();
      await this.loadProducts();
    });
  }

  editProduct(product: Product) {
    this.editingProductId.set(product.id);
    this.productForm.setValue({ name: product.name, categoryId: this.selectedId() ?? 0 });
  }

  deleteProduct(product: Product) {
    if (!confirm(`Delete product "${product.name}"?`)) return;
    void this.run(async () => {
      if ((await this.fetchListingCount(product.id)) > 0) {
        await this.loadProducts();
        throw new Error('This product still has listings. Clear them first.');
      }
      await firstValueFrom(this.http.delete(`${API}/products/${product.id}`));
      if (this.editingProductId() === product.id) this.resetProductForm();
      await this.loadProducts();
    });
  }

  clearListings(product: Product) {
    if (!confirm(`Remove ALL listings of "${product.name}"? This affects sellers.`)) return;
    void this.run(async () => {
      await firstValueFrom(this.http.delete(`${API}/products/${product.id}/listings`));
      await this.loadProducts();
    });
  }

  resetProductForm() {
    this.editingProductId.set(null);
    this.productForm.reset({ categoryId: this.selectedId() ?? 0 });
  }

  // ---------- data ----------

  private async loadCategories() {
    this.categories.set(await firstValueFrom(this.http.get<Category[]>(`${API}/categories`)));
  }

  private async fetchProducts(categoryId: number) {
    // GET /products returns every product, so filter here.
    const all = await firstValueFrom(this.http.get<any[]>(`${API}/products`));
    if (all.some(p => (p.category?.id ?? p.categoryId) === undefined)) {
      // Never report a category as empty when we can't tell.
      throw new Error('Products are missing their category in the API response.');
    }
    return all
      .filter(p => (p.category?.id ?? p.categoryId) === categoryId)
      .map(p => ({ id: p.id as number, name: p.name as string }));
  }

  private async fetchListingCount(productId: number) {
    const res = await firstValueFrom(
      this.http.get<any>(`${API}/listings`, { params: { productId, size: 1 } }),
    );
    const total = res.totalElements ?? res.page?.totalElements;
    if (total === undefined) throw new Error('Could not read the listing count.');
    return total as number;
  }

  private async loadProducts() {
    const categoryId = this.selectedId();
    if (categoryId === null) return;
    this.productsLoaded.set(false);
    this.products.set([]);
    this.loadingProducts.set(true);
    try {
      const found = await this.fetchProducts(categoryId);
      const products = await Promise.all(
        found.map(async p => ({ ...p, listingCount: await this.fetchListingCount(p.id) })),
      );
      if (this.selectedId() !== categoryId) return; // user switched meanwhile
      this.products.set(products);
      this.productsLoaded.set(true);
    } finally {
      this.loadingProducts.set(false);
    }
  }

  /** One place for the busy state and error messages. */
  private async run(action: () => Promise<void>) {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set(null);
    try {
      await action();
    } catch (err) {
      this.error.set(this.messageFor(err));
    } finally {
      this.busy.set(false);
    }
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      return err.error?.error?.message
        ?? (err.status === 409 ? 'That conflicts with existing data.' : 'Request failed.');
    }
    return err instanceof Error ? err.message : 'Something went wrong.';
  }
}
