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
@Table(name = "guide_steps")
public class GuideStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "guide_id")
    private Guide guide;

    @Column(nullable = false)
    private int position;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private WikiSource source;

    @Column(name = "page_title", nullable = false, length = 255)
    private String pageTitle;

    @Column(length = 500)
    private String note;

    protected GuideStep() {
    }

    public GuideStep(Guide guide, int position, WikiSource source, String pageTitle, String note) {
        this.guide = guide;
        this.position = position;
        this.source = source;
        this.pageTitle = pageTitle;
        this.note = note;
    }

    public int getPosition() {
        return position;
    }

    public WikiSource getSource() {
        return source;
    }

    public String getPageTitle() {
        return pageTitle;
    }

    public String getNote() {
        return note;
    }
}
