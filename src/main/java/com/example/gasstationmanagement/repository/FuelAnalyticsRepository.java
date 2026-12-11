package com.example.gasstationmanagement.repository;

import com.example.gasstationmanagement.dto.response.FuelAnalyticsResponse;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Types;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Repository
public class FuelAnalyticsRepository {
    private final JdbcClient jdbcClient;

    public FuelAnalyticsRepository(DataSource dataSource) {
        this.jdbcClient = JdbcClient.create(dataSource);
    }

    public List<FuelAnalyticsResponse> getStatistics(LocalDate dateFrom, LocalDate dateTo, UUID fuelTypeId) {
        LocalDate endExclusive = dateTo.plusDays(1);
        return jdbcClient.sql("""
                with sales as (
                    select fuel_type_id, sum(quantity_liters) as volume, sum(total_cost) as revenue
                    from fueling_operation
                    where status = 'COMPLETED' and completed_at >= :periodStart and completed_at < :periodEnd
                    group by fuel_type_id
                ), receipts as (
                    select fuel_type_id, sum(volume_liters) as volume, sum(total_price) as cost,
                           count(*) filter (where total_price is null) as without_price
                    from fuel_delivery
                    where status = 'COMPLETED' and completed_at >= :periodStart and completed_at < :periodEnd
                    group by fuel_type_id
                ), pending as (
                    select fuel_type_id, count(*) as delivery_count
                    from fuel_delivery
                    where status in ('CREATED', 'IN_TRANSIT', 'DELIVERED')
                      and created_at >= :periodStart and created_at < :periodEnd
                    group by fuel_type_id
                )
                select fuel.id, fuel.code, fuel.name,
                       coalesce(sales.volume, 0) as sold_volume,
                       coalesce(sales.revenue, 0) as revenue,
                       coalesce(receipts.volume, 0) as received_volume,
                       coalesce(receipts.cost, 0) as purchase_cost,
                       coalesce(pending.delivery_count, 0) as pending_deliveries,
                       round(coalesce(sales.volume, 0) / :days, 3) as average_daily_volume,
                       coalesce(receipts.without_price, 0) as delivered_without_price
                from fuel_type fuel
                left join sales on sales.fuel_type_id = fuel.id
                left join receipts on receipts.fuel_type_id = fuel.id
                left join pending on pending.fuel_type_id = fuel.id
                where cast(:fuelTypeId as uuid) is null or fuel.id = cast(:fuelTypeId as uuid)
                order by fuel.code
                """)
                .param("periodStart", dateFrom.atStartOfDay())
                .param("periodEnd", endExclusive.atStartOfDay())
                .param("days", ChronoUnit.DAYS.between(dateFrom, endExclusive))
                .param("fuelTypeId", fuelTypeId, Types.OTHER)
                .query((row, index) -> new FuelAnalyticsResponse(
                        row.getObject("id", UUID.class),
                        row.getString("code"),
                        row.getString("name"),
                        row.getBigDecimal("sold_volume"),
                        row.getBigDecimal("revenue"),
                        row.getBigDecimal("received_volume"),
                        row.getBigDecimal("purchase_cost"),
                        row.getLong("pending_deliveries"),
                        row.getBigDecimal("average_daily_volume"),
                        row.getLong("delivered_without_price")
                ))
                .list();
    }
}
