export interface ReviewRequest {
  rating: number;
  comment?: string | null;
}

export interface ReviewUpdateRequest {
  rating?: number;
  comment?: string;
}

export interface ReviewResponse {
  reviewId: number;
  authorId: number;
  sellerId: number;
  rating: number;
  comment: string | null;
  createdAt: string;
}
