INSERT INTO matiere (id, code, intitule, coefficient) VALUES
(1, 'WEB', 'Développement web et mobile', 3),
(2, 'CRYPTO', 'Cryptographie appliquée', 3),
(3, 'RES', 'Sécurité des réseaux', 2),
(4, 'SYS', 'Sécurité des systèmes', 2),
(5, 'ANG', 'Anglais technique', 1);


INSERT INTO note (etudiant_id, matiere_id, valeur, commentaire) VALUES
(3, 1, 15.5, 'Bon travail'),
(3, 2, 9, 'À revoir'),
(4, 1, 12, ''),
(4, 3, 17, 'Très bien'),
(5, 2, 8.5, 'Absent au TP');