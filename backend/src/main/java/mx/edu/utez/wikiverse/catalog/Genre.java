package mx.edu.utez.wikiverse.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "genres")
public class Genre extends NamedCatalog {
}
