INSERT INTO category (name)
VALUES ('Consoles'), ('Games'), ('Accessories')
ON CONFLICT (name) DO NOTHING;

INSERT INTO product (name, category_id)
SELECT v.name, c.id
FROM (VALUES
    -- Retro Consoles
    ('NES', 'Consoles'),
    ('Super Nintendo Entertainment System', 'Consoles'),
    ('Nintendo 64', 'Consoles'),
    ('GameCube', 'Consoles'),
    ('Game Boy Advance SP', 'Consoles'),
    ('Sega Genesis', 'Consoles'),
    ('Dreamcast', 'Consoles'),
    ('PlayStation', 'Consoles'),
    ('PlayStation 2', 'Consoles'),

    -- Platform-level Games
    ('NES Game', 'Games'),
    ('Super Nintendo Game', 'Games'),
    ('Nintendo 64 Game', 'Games'),
    ('GameCube Game', 'Games'),
    ('Game Boy Advance Game', 'Games'),
    ('Sega Genesis Game', 'Games'),
    ('Dreamcast Game', 'Games'),
    ('PlayStation Game', 'Games'),
    ('PlayStation 2 Game', 'Games'),

    -- Console Controllers (Accessories)
    ('NES Controller', 'Accessories'),
    ('SNES Controller', 'Accessories'),
    ('Nintendo 64 Controller', 'Accessories'),
    ('GameCube Controller', 'Accessories'),
    ('Sega Genesis Controller', 'Accessories'),
    ('Dreamcast Controller', 'Accessories'),
    ('DualShock (PlayStation Controller)', 'Accessories'),
    ('DualShock 2 (PlayStation 2 Controller)', 'Accessories')
) AS v(name, category_name)
JOIN category c ON c.name = v.category_name
ON CONFLICT (name) DO NOTHING;