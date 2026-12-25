CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    email VARCHAR(100) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    password VARCHAR(100) NOT NULL,
    phone VARCHAR(15),
    role ENUM('ADMIN','CUSTOMER') NOT NULL,
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT UK_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    description VARCHAR(500),
    image VARCHAR(500),
    updated_at DATETIME(6),
    category_name VARCHAR(150) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    description TEXT,
    image_url VARCHAR(255),
    name VARCHAR(100) NOT NULL,
    price DECIMAL(12,2) NOT NULL,
    sku VARCHAR(100) NOT NULL,
    stock_quantity INT NOT NULL,
    updated_at DATETIME(6),
    category_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UK_products_sku UNIQUE (sku),
    CONSTRAINT FK_products_category FOREIGN KEY (category_id)
        REFERENCES categories (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE carts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6),
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UK_carts_user UNIQUE (user_id),
    CONSTRAINT FK_carts_user FOREIGN KEY (user_id)
        REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE cart_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    price_at_addition DECIMAL(12,2) NOT NULL,
    quantity INT NOT NULL,
    updated_at DATETIME(6),
    cart_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_cart_product UNIQUE (cart_id, product_id),
    CONSTRAINT FK_cart_items_cart FOREIGN KEY (cart_id)
        REFERENCES carts (id),
    CONSTRAINT FK_cart_items_product FOREIGN KEY (product_id)
        REFERENCES products (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE addresses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    address_line1 VARCHAR(255) NOT NULL,
    address_line2 VARCHAR(255),
    city VARCHAR(100) NOT NULL,
    country VARCHAR(100) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    is_default BIT NOT NULL,
    phone VARCHAR(15) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    state VARCHAR(100) NOT NULL,
    updated_at DATETIME(6),
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT FK_addresses_user FOREIGN KEY (user_id)
        REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    status ENUM(
        'CANCELLED',
        'CONFIRMED',
        'DELIVERED',
        'OUT_FOR_DELIVERY',
        'PACKED',
        'PENDING',
        'SHIPPED'
    ) NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,
    updated_at DATETIME(6),
    address_id BIGINT,
    user_id BIGINT NOT NULL,
    delivery_address_line1 VARCHAR(255),
    delivery_address_line2 VARCHAR(255),
    delivery_city VARCHAR(100),
    delivery_country VARCHAR(100),
    delivery_full_name VARCHAR(100),
    delivery_phone VARCHAR(15),
    delivery_postal_code VARCHAR(20),
    delivery_state VARCHAR(100),
    PRIMARY KEY (id),
    CONSTRAINT FK_orders_address FOREIGN KEY (address_id)
        REFERENCES addresses (id),
    CONSTRAINT FK_orders_user FOREIGN KEY (user_id)
        REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE order_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    product_image VARCHAR(500),
    product_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT FK_order_items_order FOREIGN KEY (order_id)
        REFERENCES orders (id),
    CONSTRAINT FK_order_items_product FOREIGN KEY (product_id)
        REFERENCES products (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    amount DECIMAL(12,2) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    mock_payment BIT NOT NULL,
    payment_method ENUM('CARD','COD','UPI','WALLET') NOT NULL,
    status ENUM('FAILED','PENDING','REFUNDED','REFUND_REQUESTED','SUCCESS') NOT NULL,
    transaction_reference VARCHAR(100),
    updated_at DATETIME(6),
    order_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UK_payments_order UNIQUE (order_id),
    CONSTRAINT FK_payments_order FOREIGN KEY (order_id)
        REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
