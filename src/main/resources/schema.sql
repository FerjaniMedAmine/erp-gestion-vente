CREATE TABLE IF NOT EXISTS customers (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(150) NOT NULL CHECK (btrim(name) <> ''),
    email varchar(254) NOT NULL CHECK (btrim(email) <> ''),
    phone varchar(40) NOT NULL DEFAULT '',
    billing_address varchar(300) NOT NULL DEFAULT ''
);
CREATE UNIQUE INDEX IF NOT EXISTS customers_email_unique ON customers (lower(email));

CREATE TABLE IF NOT EXISTS products (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku varchar(50) UNIQUE NOT NULL CHECK (sku = upper(btrim(sku)) AND sku <> ''),
    name varchar(150) NOT NULL CHECK (btrim(name) <> ''),
    kind varchar(10) NOT NULL CHECK (kind IN ('BIEN', 'SERVICE')),
    unit_price numeric(12,2) NOT NULL CHECK (unit_price >= 0),
    currency varchar(3) NOT NULL CHECK (currency IN ('CDF', 'EUR', 'USD'))
);

CREATE TABLE IF NOT EXISTS roles (code text PRIMARY KEY);
CREATE TABLE IF NOT EXISTS permissions (code text PRIMARY KEY);
CREATE TABLE IF NOT EXISTS role_permissions (
    role_code text REFERENCES roles(code),
    permission_code text REFERENCES permissions(code),
    PRIMARY KEY (role_code, permission_code)
);
CREATE TABLE IF NOT EXISTS app_users (
    username text PRIMARY KEY,
    password_hash text NOT NULL,
    role_code text NOT NULL REFERENCES roles(code)
);
