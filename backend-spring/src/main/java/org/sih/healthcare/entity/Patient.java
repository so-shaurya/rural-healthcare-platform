package org.sih.healthcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "patients")
public class Patient extends BaseEntity {
    @Column(name = "external_id", nullable = false, unique = true, length = 80)
    private String externalId;
    @Column(name = "full_name", length = 160)
    private String fullName;
    private Integer age;
    @Column(length = 20)
    private String sex;
    @Column(length = 40)
    private String phone;
    @Column(name = "village_id", length = 80)
    private String villageId;
    @OneToMany(mappedBy = "patient")
    private List<Encounter> encounters = new ArrayList<>();

    public String getExternalId() { return externalId; }
    public String getFullName() { return fullName; }
    public Integer getAge() { return age; }
    public String getSex() { return sex; }
    public String getPhone() { return phone; }
    public String getVillageId() { return villageId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setAge(Integer age) { this.age = age; }
    public void setSex(String sex) { this.sex = sex; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setVillageId(String villageId) { this.villageId = villageId; }
}
