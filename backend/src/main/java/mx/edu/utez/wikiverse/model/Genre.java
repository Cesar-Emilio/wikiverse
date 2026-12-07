package mx.edu.utez.wikiverse.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "genres")
public class Genre extends NamedCatalog {
}
