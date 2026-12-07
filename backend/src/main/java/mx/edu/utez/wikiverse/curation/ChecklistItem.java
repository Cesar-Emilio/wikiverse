package mx.edu.utez.wikiverse.curation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import mx.edu.utez.wikiverse.catalog.WikiSource;

@Entity
@Table(name = "checklist_items")
public class ChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_id")
    private Checklist checklist;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 160)
    private String label;

    /** Página de wiki opcional con más información del elemento. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private WikiSource source;

    @Column(name = "page_title", length = 255)
    private String pageTitle;

    protected ChecklistItem() {
    }

    public ChecklistItem(Checklist checklist) {
        this.checklist = checklist;
    }

    public void update(int position, String label, WikiSource source, String pageTitle) {
        this.position = position;
        this.label = label;
        this.source = source;
        this.pageTitle = pageTitle;
    }

    public Long getId() {
        return id;
    }

    public int getPosition() {
        return position;
    }

    public String getLabel() {
        return label;
    }

    public WikiSource getSource() {
        return source;
    }

    public String getPageTitle() {
        return pageTitle;
    }
}
