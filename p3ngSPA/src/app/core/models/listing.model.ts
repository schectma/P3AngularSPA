import { Product } from './product.model';

export type ListingCondition = 'new' | 'open_box' | 'refurbished' | 'used';
export type SaleType = 'fixed' | 'auction';

export interface ListingRequest {
  productId: number;
  name: string;
  description?: string | null;
  price: number;
  stockQuantity: number;
  imageUrl?: string | null;
  condition: ListingCondition;
  saleType: SaleType;
  auctionEndsAt?: string | null;
  isActive?: boolean | null;
}

export interface BidRequest {
  amount: number;
}

export interface ListingSummary {
  id: number;
  name: string;
  condition: ListingCondition;
  price: number;
  productName: string;
  imageUrl: string | null;
  saleType: SaleType;
  stockQuantity: number;
  isActive: boolean;
}

export interface ListingDetail {
  id: number;
  product: Product;
  seller: {
    id: number;
    displayName: string;
  };
  name: string;
  description: string | null;
  price: number;
  stockQuantity: number;
  imageUrl: string | null;
  condition: ListingCondition;
  saleType: SaleType;
  auctionEndsAt: string | null;
  active: boolean;
}

export interface ListingFilters {
  productId?: number;
  categoryId?: number;
  sellerId?: number;
  minPrice?: number;
  maxPrice?: number;
  query?: string;
  saleType?: SaleType;
  condition?: ListingCondition;
  page?: number;
  size?: number;
  sort?: string | string[];
  isActive?: boolean | true;
}

export interface SpringPage<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
  numberOfElements: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

export interface BidResponse {
  bidId: number;
  listingId: number;
  bidderId: number;
  amount: number;
  createdAt: string;
}
