```mermaid
erDiagram
    USER {
        bigint id PK
        string email UK
        string password_hash
        string display_name
        datetime created_at
    }

    PRODUCT {
        bigint id PK
        bigint category_id FK
        string name
    }

    LISTING {
        bigint id PK
        bigint product_id FK
        bigint seller_id FK
        string name
        string description
        decimal price
        int stock_quantity
        string condition
        string sale_type
        datetime auction_ends_at
        string image_url
        boolean active
    }

    CATEGORY {
        bigint id PK
        string name
    }

    FAVORITE {
        bigint user_id PK,FK
        bigint listing_id PK,FK
        datetime created_at
    }

    PRICE_HISTORY {
        bigint id PK
        bigint listing_id FK
        decimal old_price
        decimal new_price
        datetime changed_at
    }

    NOTIFICATION {
        bigint id PK
        bigint user_id FK
        bigint listing_id FK
        string type
        string message
        boolean is_read
        datetime created_at
    }

    CART {
        bigint id PK
        bigint user_id FK
    }

    CART_ITEM {
        bigint id PK
        bigint cart_id FK
        bigint listing_id FK
        int quantity
    }

    PAYMENT_METHOD {
        bigint id PK
        bigint user_id FK
        string provider
        string provider_token
        string last_four
    }

    PURCHASE_ORDER {
        bigint id PK
        bigint buyer_id FK
        bigint payment_method_id FK
        decimal total
        string status
        datetime created_at
    }

    ORDER_ITEM {
        bigint id PK
        bigint order_id FK
        bigint listing_id FK
        int quantity
        decimal unit_price
    }

    SELLER_REVIEW {
        bigint id PK
        bigint reviewer_id FK
        bigint seller_id FK
        int rating
        string comment
        datetime created_at
    }

    TRADE {
        bigint id PK
        bigint initiator_id FK
        bigint recipient_id FK
        string status
        datetime created_at
    }

    TRADE_ITEM {
        bigint id PK
        bigint trade_id FK
        bigint listing_id FK
        bigint offered_by_id FK
        int quantity
    }

    USER ||--o{ LISTING : sells
    CATEGORY ||--o{ PRODUCT : categorizes
    PRODUCT ||--o{ LISTING : listed_as

    USER ||--o{ FAVORITE : saves
    LISTING ||--o{ FAVORITE : favorited_by

    LISTING ||--o{ PRICE_HISTORY : has
    USER ||--o{ NOTIFICATION : receives
    LISTING |o--o{ NOTIFICATION : triggers

    USER ||--o| CART : owns
    CART ||--o{ CART_ITEM : contains
    LISTING ||--o{ CART_ITEM : added_to

    USER ||--o{ PAYMENT_METHOD : stores
    USER ||--o{ PURCHASE_ORDER : places
    PAYMENT_METHOD |o--o{ PURCHASE_ORDER : used_for
    PURCHASE_ORDER ||--|{ ORDER_ITEM : contains
    LISTING ||--o{ ORDER_ITEM : purchased_as

    USER ||--o{ SELLER_REVIEW : writes
    USER ||--o{ SELLER_REVIEW : receives

    USER ||--o{ TRADE : initiates
    USER ||--o{ TRADE : receives
    TRADE ||--|{ TRADE_ITEM : includes
    LISTING ||--o{ TRADE_ITEM : offered_as
    USER ||--o{ TRADE_ITEM : offers
```