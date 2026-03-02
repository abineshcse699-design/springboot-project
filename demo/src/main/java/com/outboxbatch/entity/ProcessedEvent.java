package com.outboxbatch.entity;

import jakarta.persistence.*;
import java.util.Date;

@Entity
@Table(name = "PROCESSED_EVENTS")
public class ProcessedEvent {

    @Id
    @Column(name = "TRANID")
    private Long tranid;

    @Column(name = "STATUS")
    private String status;

    @Column(name = "CREATEDT")
    @Temporal(TemporalType.TIMESTAMP)
    private Date createdt;

    @Column(name = "UPDATEDT")
    @Temporal(TemporalType.TIMESTAMP)
    private Date updatedt;

    // Getters & Setters

    public Long getTranid() { return tranid; }
    public void setTranid(Long tranid) { this.tranid = tranid; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Date getCreatedt() { return createdt; }
    public void setCreatedt(Date createdt) { this.createdt = createdt; }

    public Date getUpdatedt() { return updatedt; }
    public void setUpdatedt(Date updatedt) { this.updatedt = updatedt; }
}