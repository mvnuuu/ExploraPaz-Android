package cl.duoc.mpazpro.backend.config;

import cl.duoc.mpazpro.backend.model.DidacticUnitEntity;
import cl.duoc.mpazpro.backend.dto.UserDtos.RegisterRequest;
import cl.duoc.mpazpro.backend.repository.DidacticUnitRepository;
import cl.duoc.mpazpro.backend.repository.UserRepository;
import cl.duoc.mpazpro.backend.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUnits(DidacticUnitRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.saveAll(List.of(
                        new DidacticUnitEntity(1, "LENGUAJE", "Comprendemos una historia", "DEMO-LEN-01",
                                "Reconocer información explícita de un relato breve.",
                                "Lee con calma: Ana tiene una bicicleta roja. Cada tarde va al parque con su papá.",
                                "Ejemplo: Si preguntan de qué color es la bicicleta, buscamos la palabra 'roja'.",
                                "¿De qué color es la bicicleta de Ana?",
                                List.of("Azul", "Roja", "Verde", "Amarilla"), 1, "", "BORRADOR"),
                        new DidacticUnitEntity(2, "MATEMATICA", "Sumamos hasta 20", "DEMO-MAT-01",
                                "Resolver sumas simples con números naturales hasta 20.",
                                "Para sumar, juntamos cantidades. Si tienes 7 lápices y agregas 5, obtienes 12.",
                                "Ejemplo: 4 + 3 = 7, porque contamos cuatro y luego tres más.",
                                "¿Cuánto es 8 + 6?",
                                List.of("12", "13", "14", "16"), 2, "", "BORRADOR"),
                        new DidacticUnitEntity(3, "CIENCIAS", "Seres vivos y su entorno", "DEMO-CIE-01",
                                "Distinguir características generales de los seres vivos.",
                                "Las plantas necesitan agua y luz para crecer. También son seres vivos.",
                                "Ejemplo: Una semilla puede germinar y convertirse en una planta.",
                                "¿Qué necesita una planta para crecer?",
                                List.of("Solo una piedra", "Agua y luz", "Solo plástico", "Nada"), 1, "", "BORRADOR"),
                        new DidacticUnitEntity(4, "HISTORIA", "Mi comunidad", "DEMO-HIS-01",
                                "Reconocer servicios y lugares de la comunidad.",
                                "En nuestra comunidad hay lugares donde las personas reciben ayuda, como la biblioteca y el consultorio.",
                                "Ejemplo: A una biblioteca vamos a leer o pedir libros prestados.",
                                "¿Dónde podemos pedir libros prestados?",
                                List.of("Biblioteca", "Semáforo", "Estacionamiento", "Paradero"), 0, "", "BORRADOR")
                ));
            }
        };
    }

    /** Cuentas de demostración (datos ficticios), una por rol. Ver docs/CONTRATO_USUARIOS.md. */
    @Bean
    CommandLineRunner seedUsers(UserRepository repository, UserService service) {
        return args -> {
            if (repository.count() == 0) {
                service.crear(new RegisterRequest("Admin Demo", "admin@explorapaz.cl", "Admin2026", "ADMINISTRADOR", "toby"));
                service.crear(new RegisterRequest("Jefatura Demo", "utp@explorapaz.cl", "Utp2026x", "UTP", "toby"));
                service.crear(new RegisterRequest("Docente Demo", "doc001@explorapaz.cl", "Docente2026", "DOCENTE", "toby"));
                service.crear(new RegisterRequest("Estudiante Demo", "est001@explorapaz.cl", "Estudiante2026", "ESTUDIANTE", "toby"));
            }
        };
    }
}
