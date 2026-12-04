INSERT INTO roles VALUES ('LECTEUR'), ('COMMERCIAL'), ('RESPONSABLE') ON CONFLICT DO NOTHING;
INSERT INTO permissions VALUES ('customers:read'), ('customers:create'), ('products:read'), ('products:create') ON CONFLICT DO NOTHING;
INSERT INTO role_permissions VALUES
    ('LECTEUR','customers:read'), ('LECTEUR','products:read'),
    ('COMMERCIAL','customers:read'), ('COMMERCIAL','products:read'), ('COMMERCIAL','customers:create'),
    ('RESPONSABLE','customers:read'), ('RESPONSABLE','products:read'),
    ('RESPONSABLE','customers:create'), ('RESPONSABLE','products:create')
ON CONFLICT DO NOTHING;
INSERT INTO app_users VALUES ('lecteur','$2b$12$jwUEZfJ2cR9uFCcKpdQlcemUzsvVvtiDA2n0uogR7Cs6gUHrf0N92','LECTEUR') ON CONFLICT DO NOTHING;
INSERT INTO app_users VALUES ('commercial','$2b$12$AK9BH6Nq.HAr8bpa.ALRQuxWo9Alys2bm7UqsztPXiLitXHUP84.e','COMMERCIAL') ON CONFLICT DO NOTHING;
INSERT INTO app_users VALUES ('responsable','$2b$12$25MsIV.GunRMxliwBQzcKuIs0jKanM0nV79dpRDIBhkn9V5cAZw4O','RESPONSABLE') ON CONFLICT DO NOTHING;
