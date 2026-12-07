package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.NamedCatalog;
import mx.edu.utez.wikiverse.repository.NamedCatalogRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;
import java.util.function.Supplier;

/**
 * CRUD común para los catálogos que solo tienen nombre. Cada subclase indica su repositorio
 * y cómo saber si un registro está en uso para no eliminarlo.
 */
public abstract class NamedCatalogController<T extends NamedCatalog> {

    private final NamedCatalogRepository<T> repository;
    private final Supplier<T> factory;
    private final String singular;

    protected NamedCatalogController(NamedCatalogRepository<T> repository, Supplier<T> factory, String singular) {
        this.repository = repository;
        this.factory = factory;
        this.singular = singular;
    }

    protected abstract boolean isInUse(Long id);

    @GetMapping
    @Transactional(readOnly = true)
    public List<NamedItem> list() {
        return repository.findAllByOrderByNameAsc().stream().map(NamedItem::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public NamedItem create(@Valid @RequestBody NameRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Ya existe " + singular + " con ese nombre");
        }
        T entity = factory.get();
        entity.setName(name);
        return NamedItem.from(repository.save(entity));
    }

    @PutMapping("/{id}")
    @Transactional
    public NamedItem update(@PathVariable Long id, @Valid @RequestBody NameRequest request) {
        T entity = repository.findById(id).orElseThrow(() -> ApiException.notFound("El registro no existe"));
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw ApiException.conflict("Ya existe " + singular + " con ese nombre");
        }
        entity.setName(name);
        return NamedItem.from(entity);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw ApiException.notFound("El registro no existe");
        }
        if (isInUse(id)) {
            throw ApiException.conflict("No se puede eliminar porque hay juegos que lo usan");
        }
        repository.deleteById(id);
    }

    public record NameRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 60, message = "El nombre puede tener hasta 60 caracteres")
            String name) {
    }

    public record NamedItem(Long id, String name) {
        static NamedItem from(NamedCatalog entity) {
            return new NamedItem(entity.getId(), entity.getName());
        }
    }
}
