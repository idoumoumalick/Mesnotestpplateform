package mr.fst.mesnotes;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

@WebListener
public class Base implements ServletContextListener {

    public static Connection connexion() throws SQLException {
        return DriverManager.getConnection(
            "jdbc:h2:mem:mesnotes;DB_CLOSE_DELAY=-1", "sa", "");
    }

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try (Connection c = connexion(); Statement st = c.createStatement()) {

            st.execute("""
                CREATE TABLE matiere (
                    id INT PRIMARY KEY,
                    intitule VARCHAR(80),
                    coefficient INT
                )
            """);

            st.execute("""
                CREATE TABLE note (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    etudiant_id INT,
                    matiere_id INT,
                    valeur DECIMAL(4,2),
                    commentaire VARCHAR(500)
                )
            """);

            st.execute("""
                INSERT INTO matiere VALUES
                    (1, 'Développement web et mobile', 3),
                    (2, 'Cryptographie appliquée', 3),
                    (3, 'Sécurité des réseaux', 2),
                    (4, 'Sécurité des systèmes', 2),
                    (5, 'Anglais technique', 1)
            """);

            st.execute("""
                INSERT INTO note (etudiant_id, matiere_id, valeur, commentaire) VALUES
                    (3, 1, 15.5, 'Bon travail'),
                    (3, 2, 9,    'À revoir'),
                    (4, 1, 12,   ''),
                    (4, 3, 17,   'Très bien'),
                    (5, 2, 8.5,  'Absent au TP')
            """);

            System.out.println("[Base] prête");

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}