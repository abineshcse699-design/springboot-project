package com.outboxbatch.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "OUTBOX_EVENTS")
public class OutboxEvent {

    @Id
    @Column(name = "TRANID")
    private Long tranid;

    @Column(name = "STATUS")
    private String status;

    @Column(name = "ISPUBLISHED")
    private String ispublished;

    @Column(name = "RETRYCOUNT")
    private Integer retrycount;

    // Getters and Setters

    public Long getTranid() { return tranid; }
    public void setTranid(Long tranid) { this.tranid = tranid; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getIspublished() { return ispublished; }
    public void setIspublished(String ispublished) { this.ispublished = ispublished; }

    public Integer getRetrycount() { return retrycount; }
    public void setRetrycount(Integer retrycount) { this.retrycount = retrycount; }

}