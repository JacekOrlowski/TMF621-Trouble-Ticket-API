package tmf621.ticket.adapter.out.persistence.entity;

import jakarta.persistence.*;
import tmf621.ticket.domain.model.TicketStatus;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "trouble_ticket", indexes = @Index(columnList = "tenant_id, creation_date"))
public class TroubleTicketEntity {
    @Id
    private UUID id;

    @Version
    private Long version;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private String tenantId;

    private String atType;

    private String name;

    @Column(length = 4000, nullable = false)
    private String description;

    @Column(nullable = false)
    private String severity;

    @Column(nullable = false)
    private String ticketType;

    private String priority;

    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    @Column(name = "creation_date", nullable = false, updatable = false)
    private OffsetDateTime creationDate;

    private OffsetDateTime lastUpdate;

    @ElementCollection
    @CollectionTable(name = "ticket_related_entity", joinColumns = @JoinColumn(name = "ticket_id"))
    @OrderColumn(name = "position_index")
    private List<RelatedEntity> relatedEntity = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "ticket_related_party", joinColumns = @JoinColumn(name = "ticket_id"))
    @OrderColumn(name = "position_index")
    private List<RelatedPartyEntity> relatedParty = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "ticket_external_identifier", joinColumns = @JoinColumn(name = "ticket_id"))
    @OrderColumn(name = "position_index")
    private List<ExternalIdentifierEntity> externalIdentifier = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "ticket_status_history", joinColumns = @JoinColumn(name = "ticket_id"))
    @OrderColumn(name = "position_index")
    private List<StatusChangeEntity> statusChangeHistory = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "ticket_note", joinColumns = @JoinColumn(name = "ticket_id"))
    @OrderColumn(name = "position_index")
    private List<NoteEntity> note = new ArrayList<>();

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getAtType() {
        return atType;
    }

    public void setAtType(String atType) {
        this.atType = atType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getTicketType() {
        return ticketType;
    }

    public void setTicketType(String ticketType) {
        this.ticketType = ticketType;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public OffsetDateTime getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(OffsetDateTime creationDate) {
        this.creationDate = creationDate;
    }

    public OffsetDateTime getLastUpdate() {
        return lastUpdate;
    }

    public void setLastUpdate(OffsetDateTime lastUpdate) {
        this.lastUpdate = lastUpdate;
    }

    public List<RelatedEntity> getRelatedEntity() {
        return relatedEntity;
    }

    public void setRelatedEntity(List<RelatedEntity> relatedEntity) {
        this.relatedEntity = relatedEntity;
    }

    public List<RelatedPartyEntity> getRelatedParty() {
        return relatedParty;
    }

    public void setRelatedParty(List<RelatedPartyEntity> relatedParty) {
        this.relatedParty = relatedParty;
    }

    public List<ExternalIdentifierEntity> getExternalIdentifier() {
        return externalIdentifier;
    }

    public void setExternalIdentifier(List<ExternalIdentifierEntity> externalIdentifier) {
        this.externalIdentifier = externalIdentifier;
    }

    public List<StatusChangeEntity> getStatusChangeHistory() {
        return statusChangeHistory;
    }

    public List<NoteEntity> getNote() {
        return note;
    }
}
