-- ============================================================
-- User Service — Schéma initial complet
-- DB : users_db
-- ============================================================

-- ── Utilisateurs ─────────────────────────────────────────────

CREATE TABLE users (
    id                     BIGSERIAL    PRIMARY KEY,
    username               VARCHAR(100) NOT NULL UNIQUE,
    email                  VARCHAR(150) NOT NULL UNIQUE,
    password               VARCHAR(255) NOT NULL,
    first_name             VARCHAR(100),
    last_name              VARCHAR(100),
    phone                  VARCHAR(20),
    active                 BOOLEAN      NOT NULL DEFAULT true,
    email_verified         BOOLEAN      NOT NULL DEFAULT false,
    account_locked         BOOLEAN      NOT NULL DEFAULT false,
    failed_login_attempts  INTEGER               DEFAULT 0,
    lock_time              TIMESTAMP,
    primary_center_id      BIGINT,
    region_id              BIGINT,
    last_login             TIMESTAMP,
    password_changed_at    TIMESTAMP,
    created_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP,
    created_by             VARCHAR(100)
);

CREATE TABLE user_centers (
    user_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    center_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, center_id)
);

-- ── Rôles & Permissions ───────────────────────────────────────

CREATE TABLE permissions (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    resource    VARCHAR(50),
    action      VARCHAR(50)
);

CREATE TABLE roles (
    id          BIGSERIAL   PRIMARY KEY,
    name        VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL REFERENCES roles(id)       ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- ── Tokens ───────────────────────────────────────────────────

CREATE TABLE refresh_tokens (
    id          BIGSERIAL    PRIMARY KEY,
    token       VARCHAR(500) NOT NULL UNIQUE,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expires_at  TIMESTAMP    NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked     BOOLEAN      NOT NULL DEFAULT false,
    device_info VARCHAR(255),
    ip_address  VARCHAR(45)
);

-- ── Notifications ─────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS app_notifications (
    id                 BIGSERIAL    PRIMARY KEY,
    recipient_username VARCHAR(100) NOT NULL,
    title              VARCHAR(200) NOT NULL,
    message            VARCHAR(1000) NOT NULL,
    type               VARCHAR(50)  NOT NULL DEFAULT 'INFO',
    category           VARCHAR(50)  NOT NULL DEFAULT 'SYSTEM',
    link               VARCHAR(500),
    is_read            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── Index ────────────────────────────────────────────────────

CREATE INDEX IF NOT EXISTS idx_users_username     ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_email        ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_active       ON users(active);
CREATE INDEX IF NOT EXISTS idx_users_region_id    ON users(region_id);
CREATE INDEX IF NOT EXISTS idx_users_created_by   ON users(created_by);
CREATE INDEX IF NOT EXISTS idx_users_locked       ON users(account_locked) WHERE account_locked = true;
CREATE INDEX IF NOT EXISTS idx_ucenters_center    ON user_centers(center_id);
CREATE INDEX IF NOT EXISTS idx_rtokens_token      ON refresh_tokens(token);
CREATE INDEX IF NOT EXISTS idx_rtokens_user       ON refresh_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_rtokens_expires    ON refresh_tokens(expires_at);
CREATE INDEX IF NOT EXISTS idx_notif_recipient    ON app_notifications(recipient_username);
CREATE INDEX IF NOT EXISTS idx_notif_read         ON app_notifications(is_read);
CREATE INDEX IF NOT EXISTS idx_notif_created      ON app_notifications(created_at);

-- ── Données initiales ─────────────────────────────────────────

INSERT INTO permissions (name, description, resource, action) VALUES
    ('BUDGET_CREATE',  'Créer des budgets',             'BUDGET', 'CREATE'),
    ('BUDGET_READ',    'Lire des budgets',               'BUDGET', 'READ'),
    ('BUDGET_UPDATE',  'Modifier des budgets',           'BUDGET', 'UPDATE'),
    ('BUDGET_DELETE',  'Supprimer des budgets',          'BUDGET', 'DELETE'),
    ('BUDGET_APPROVE', 'Approuver des budgets',          'BUDGET', 'APPROVE'),
    ('BUDGET_REJECT',  'Rejeter des budgets',            'BUDGET', 'REJECT'),
    ('CENTER_CREATE',  'Créer des centres',              'CENTER', 'CREATE'),
    ('CENTER_READ',    'Lire des centres',               'CENTER', 'READ'),
    ('CENTER_UPDATE',  'Modifier des centres',           'CENTER', 'UPDATE'),
    ('CENTER_DELETE',  'Supprimer des centres',          'CENTER', 'DELETE'),
    ('ORDER_CREATE',   'Créer des ordres de paiement',   'ORDER',  'CREATE'),
    ('ORDER_READ',     'Lire des ordres de paiement',    'ORDER',  'READ'),
    ('ORDER_UPDATE',   'Modifier des ordres de paiement','ORDER',  'UPDATE'),
    ('ORDER_DELETE',   'Supprimer des ordres',           'ORDER',  'DELETE'),
    ('ORDER_APPROVE',  'Approuver des ordres',           'ORDER',  'APPROVE'),
    ('USER_CREATE',    'Créer des utilisateurs',         'USER',   'CREATE'),
    ('USER_READ',      'Lire des utilisateurs',          'USER',   'READ'),
    ('USER_UPDATE',    'Modifier des utilisateurs',      'USER',   'UPDATE'),
    ('USER_DELETE',    'Supprimer des utilisateurs',     'USER',   'DELETE'),
    ('ROLE_MANAGE',    'Gérer les rôles',                'ROLE',   'MANAGE');

INSERT INTO roles (name, description) VALUES
    ('SUPER_ADMIN',  'Administrateur système : accès total, crée les régions et les admins régionaux'),
    ('ADMIN',        'Administrateur régional : gère les utilisateurs et centres de sa région'),
    ('REGISSEUR',    'Régisseur : supervise les budgets et ordres de paiement'),
    ('GESTIONNAIRE', 'Gestionnaire : crée et gère les budgets de ses centres'),
    ('MANAGER',      'Manager avec droits de validation'),
    ('STAS',         'Agent STAS : valide les recettes FBP'),
    ('CHEF_CENTRE',  'Chef de centre : valide les recettes en étape finale'),
    ('VIEWER',       'Accès lecture seule');

-- SUPER_ADMIN : toutes les permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'SUPER_ADMIN';

-- ADMIN : gestion complète sauf ROLE_MANAGE
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ADMIN'
  AND p.name IN (
    'BUDGET_READ', 'BUDGET_CREATE', 'BUDGET_UPDATE', 'BUDGET_APPROVE', 'BUDGET_REJECT',
    'CENTER_CREATE', 'CENTER_READ', 'CENTER_UPDATE', 'CENTER_DELETE',
    'ORDER_CREATE', 'ORDER_READ', 'ORDER_UPDATE', 'ORDER_APPROVE',
    'USER_CREATE', 'USER_READ', 'USER_UPDATE', 'USER_DELETE',
    'ROLE_MANAGE'
);

-- REGISSEUR : budgets + ordres en lecture/approbation
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'REGISSEUR'
  AND p.name IN (
    'BUDGET_READ', 'BUDGET_UPDATE', 'BUDGET_APPROVE', 'BUDGET_REJECT',
    'CENTER_READ',
    'ORDER_CREATE', 'ORDER_READ', 'ORDER_UPDATE', 'ORDER_APPROVE',
    'USER_READ'
);

-- GESTIONNAIRE : création budgets + ordres pour ses centres
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'GESTIONNAIRE'
  AND p.name IN (
    'BUDGET_CREATE', 'BUDGET_READ', 'BUDGET_UPDATE',
    'CENTER_READ',
    'ORDER_CREATE', 'ORDER_READ', 'ORDER_UPDATE'
);

-- MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'MANAGER'
  AND p.name IN (
    'BUDGET_CREATE', 'BUDGET_READ', 'BUDGET_UPDATE', 'BUDGET_APPROVE', 'BUDGET_REJECT',
    'CENTER_READ',
    'ORDER_CREATE', 'ORDER_READ', 'ORDER_UPDATE', 'ORDER_APPROVE',
    'USER_READ'
);

-- STAS : lecture budgets/ordres (valide recettes via API)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'STAS'
  AND p.name IN ('BUDGET_READ', 'CENTER_READ', 'ORDER_READ');

-- CHEF_CENTRE : lecture budgets/ordres (valide recettes via API)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'CHEF_CENTRE'
  AND p.name IN ('BUDGET_READ', 'CENTER_READ', 'ORDER_READ');

-- VIEWER : lecture seule
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'VIEWER'
  AND p.name IN ('BUDGET_READ', 'CENTER_READ', 'ORDER_READ');

-- Compte superadmin par défaut (mot de passe : Admin@123)
INSERT INTO users (username, email, password, first_name, last_name, active, email_verified, created_at)
VALUES (
    'superadmin',
    'superadmin@ebudget.com',
    '$2a$12$UV2h4uMRwfP5WiVkik.CduKHNGbi5I15n9zJ3eRhwIy9z//ilM.XO',
    'Super', 'Admin',
    true, true,
    CURRENT_TIMESTAMP
);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.username = 'superadmin' AND r.name = 'SUPER_ADMIN';