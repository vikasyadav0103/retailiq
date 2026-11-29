CREATE TABLE retailiq.merchants (
    id UUID PRIMARY KEY,
    business_name VARCHAR(160) NOT NULL,
    owner_name VARCHAR(120) NOT NULL,
    email VARCHAR(254),
    phone VARCHAR(20),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'INR',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_merchants_currency CHECK (currency_code ~ '^[A-Z]{3}$')
);

CREATE TABLE retailiq.products (
    id UUID PRIMARY KEY,
    merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
    sku VARCHAR(64) NOT NULL,
    name VARCHAR(180) NOT NULL,
    description VARCHAR(1000),
    unit_price NUMERIC(19,4) NOT NULL CHECK (unit_price >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_products_merchant_sku UNIQUE (merchant_id, sku)
);
CREATE INDEX ix_products_merchant_name ON retailiq.products (merchant_id, name);

CREATE TABLE retailiq.inventory_balances (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL UNIQUE REFERENCES retailiq.products(id) ON DELETE RESTRICT,
    quantity_on_hand NUMERIC(19,3) NOT NULL CHECK (quantity_on_hand >= 0),
    reorder_level NUMERIC(19,3) NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE retailiq.sales (
    id UUID PRIMARY KEY,
    merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
    sale_reference VARCHAR(80) NOT NULL,
    sold_at TIMESTAMP WITH TIME ZONE NOT NULL,
    total_amount NUMERIC(19,4) NOT NULL CHECK (total_amount >= 0),
    currency_code VARCHAR(3) NOT NULL,
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PAID'
        CHECK (payment_status IN ('PAID', 'PARTIALLY_PAID', 'UNPAID', 'REFUNDED')),
    CONSTRAINT uk_sales_merchant_reference UNIQUE (merchant_id, sale_reference),
    CONSTRAINT ck_sales_currency CHECK (currency_code ~ '^[A-Z]{3}$')
);
CREATE INDEX ix_sales_merchant_sold_at ON retailiq.sales (merchant_id, sold_at DESC);

CREATE TABLE retailiq.sale_items (
    id UUID PRIMARY KEY,
    sale_id UUID NOT NULL REFERENCES retailiq.sales(id) ON DELETE RESTRICT,
    product_id UUID NOT NULL REFERENCES retailiq.products(id) ON DELETE RESTRICT,
    quantity NUMERIC(19,3) NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(19,4) NOT NULL CHECK (unit_price >= 0),
    line_total NUMERIC(19,4) NOT NULL CHECK (line_total >= 0)
);
CREATE INDEX ix_sale_items_sale ON retailiq.sale_items (sale_id);

CREATE TABLE retailiq.expenses (
    id UUID PRIMARY KEY,
    merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(500),
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    currency_code VARCHAR(3) NOT NULL,
    incurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_expenses_currency CHECK (currency_code ~ '^[A-Z]{3}$')
);
CREATE INDEX ix_expenses_merchant_incurred_at ON retailiq.expenses (merchant_id, incurred_at DESC);

CREATE TABLE retailiq.receivables (
    id UUID PRIMARY KEY,
    merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
    invoice_number VARCHAR(80) NOT NULL,
    customer_name VARCHAR(160),
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    outstanding_amount NUMERIC(19,4) NOT NULL CHECK (outstanding_amount >= 0 AND outstanding_amount <= amount),
    currency_code VARCHAR(3) NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'CANCELLED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_receivables_merchant_invoice UNIQUE (merchant_id, invoice_number),
    CONSTRAINT ck_receivables_currency CHECK (currency_code ~ '^[A-Z]{3}$')
);
CREATE INDEX ix_receivables_merchant_due_date ON retailiq.receivables (merchant_id, due_date);
