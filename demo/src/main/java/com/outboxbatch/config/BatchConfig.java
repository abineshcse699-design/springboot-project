package com.outboxbatch.config;

import com.outboxbatch.entity.OutboxEvent;
import com.outboxbatch.entity.ProcessedEvent;

import org.springframework.batch.core.*;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.item.*;
import org.springframework.batch.item.database.*;
import org.springframework.batch.item.database.support.OraclePagingQueryProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.util.*;

@Configuration
@EnableBatchProcessing
public class BatchConfig {

    private final DataSource dataSource;
    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public BatchConfig(DataSource dataSource,
                       JobRepository jobRepository,
                       PlatformTransactionManager transactionManager) {
        this.dataSource = dataSource;
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }



    @Bean
    public Job outboxJob() {
        return new JobBuilder("outboxJob", jobRepository)
                .start(outboxStep())
                .build();
    }

    // ---------------- STEP ----------------

    @Bean
    public Step outboxStep() {
        return new StepBuilder("outboxStep", jobRepository)
                .<OutboxEvent, ProcessedEvent>chunk(5, transactionManager)
                .reader(reader())
                .processor(processor())
                .writer(compositeWriter())
                .build();
    }


    @Bean
    public JdbcPagingItemReader<OutboxEvent> reader() {

        JdbcPagingItemReader<OutboxEvent> reader = new JdbcPagingItemReader<>();
        reader.setDataSource(dataSource);
        reader.setPageSize(5);

        OraclePagingQueryProvider queryProvider = new OraclePagingQueryProvider();
        queryProvider.setSelectClause("SELECT TRANID, STATUS, ISPUBLISHED, RETRYCOUNT");
        queryProvider.setFromClause("FROM OUTBOX_EVENTS");
        queryProvider.setWhereClause("WHERE ISPUBLISHED = 'N'");

        Map<String, Order> sortKeys = new HashMap<>();
        sortKeys.put("TRANID", Order.ASCENDING);
        queryProvider.setSortKeys(sortKeys);

        reader.setQueryProvider(queryProvider);

        reader.setRowMapper((rs, rowNum) -> {
            OutboxEvent event = new OutboxEvent();
            event.setTranid(rs.getLong("TRANID"));
            event.setStatus(rs.getString("STATUS"));
            event.setIspublished(rs.getString("ISPUBLISHED"));
            event.setRetrycount(rs.getInt("RETRYCOUNT"));
            return event;
        });

        return reader;
    }



    @Bean
    public ItemProcessor<OutboxEvent, ProcessedEvent> processor() {
        return item -> {
            ProcessedEvent processed = new ProcessedEvent();
            processed.setTranid(item.getTranid());
            processed.setStatus(item.getStatus());
            processed.setCreatedt(new Date());
            processed.setUpdatedt(new Date());
            return processed;
        };
    }


    @Bean
    public ItemWriter<ProcessedEvent> compositeWriter() {

        JdbcBatchItemWriter<ProcessedEvent> insertWriter = new JdbcBatchItemWriter<>();
        insertWriter.setDataSource(dataSource);
        insertWriter.setSql(
                "INSERT INTO PROCESSED_EVENTS (TRANID, STATUS, CREATEDT, UPDATEDT) VALUES (?, ?, ?, ?)"
        );
        insertWriter.setItemPreparedStatementSetter((item, ps) -> {
            ps.setLong(1, item.getTranid());
            ps.setString(2, item.getStatus());
            ps.setTimestamp(3, new Timestamp(item.getCreatedt().getTime()));
            ps.setTimestamp(4, new Timestamp(item.getUpdatedt().getTime()));
        });
        insertWriter.afterPropertiesSet();

        JdbcBatchItemWriter<ProcessedEvent> updateOutboxWriter = new JdbcBatchItemWriter<>();
        updateOutboxWriter.setDataSource(dataSource);
        updateOutboxWriter.setSql(
                "UPDATE OUTBOX_EVENTS SET ISPUBLISHED = 'Y', RETRYCOUNT = RETRYCOUNT + 1 WHERE TRANID = ?"
        );
        updateOutboxWriter.setItemPreparedStatementSetter((item, ps) -> {
            ps.setLong(1, item.getTranid());
        });
        updateOutboxWriter.afterPropertiesSet();

        return items -> {
            insertWriter.write(items);
            updateOutboxWriter.write(items);
        };
    }
}