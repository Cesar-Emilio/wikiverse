package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.NamedCatalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;

@NoRepositoryBean
public interface NamedCatalogRepository<T extends NamedCatalog> extends JpaRepository<T, Long> {

    List<T> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
