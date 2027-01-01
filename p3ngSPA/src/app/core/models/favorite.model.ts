export interface Favorite {
  listingId: number;
  title: string;
  currentPrice: number;
}

export interface FavoritesResponse {
  favorites: Favorite[];
}