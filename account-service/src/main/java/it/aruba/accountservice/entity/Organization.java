package it.aruba.accountservice.entity;

import jakarta.persistence.*;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "organization")
@Getter
@Setter
public class Organization extends AuditableEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "id", updatable = false, nullable = false)
  private UUID id;

  @Column(name = "identifier", unique = true, nullable = false)
  private String identifier;

  @Column(name = "legal_name", nullable = false)
  private String legalName;

  @Column(name = "status", nullable = false)
  @Enumerated(EnumType.STRING)
  private OrganizationStatus status;

  @OneToMany(
      fetch = FetchType.LAZY,
      mappedBy = "organization",
      cascade = CascadeType.ALL,
      orphanRemoval = true)
  private List<OrganizationProduct> organizationProducts;
}
