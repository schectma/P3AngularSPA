import { Category } from './category.model';

export interface Product {
  id: number;
  name: string;
  category: Category;
}

export interface ProductRequest {
  name: string;
  categoryId: number;
}
