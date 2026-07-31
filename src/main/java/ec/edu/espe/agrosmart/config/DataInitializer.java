package ec.edu.espe.agrosmart.config;

import ec.edu.espe.agrosmart.entity.ProductoEntity;
import ec.edu.espe.agrosmart.repository.ProductoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(ProductoRepository repository) {
        return args -> {
            if (repository.count() == 0) {

                // Productos válidos
                repository.save(crearProducto("Cacao Nacional Premium", "8.50", 120, "exportaciones@cacao.com"));
                repository.save(crearProducto("Cacao Fino de Aroma", "9.20", 80, "ventas@cacao.com"));
                repository.save(crearProducto("Cacao Orgánico", "10.00", 60, "comercial@cacao.com"));

                // Productos inválidos
                repository.save(crearProducto("Cacao de Segunda", "0.00", 300, "ofertas@cacao.com"));
                repository.save(crearProducto("Cacao Húmedo", "7.00", 40, ""));

                System.out.println("✅ Siembra de datos completada.");
            }
        };
    }

    private ProductoEntity crearProducto(String nombre,
                                         String precio,
                                         Integer stock,
                                         String correos) {

        ProductoEntity p = new ProductoEntity();
        p.setNombreProducto(nombre);
        p.setPrecioUsd(new BigDecimal(precio));
        p.setStockKg(stock);
        p.setCategoria("Cacao");
        p.setCorreosNotificacion(correos);

        return p;
    }
}