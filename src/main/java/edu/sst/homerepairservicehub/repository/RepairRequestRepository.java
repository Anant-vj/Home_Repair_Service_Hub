package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    @Query(
            value = """
                    SELECT DISTINCT r
                    FROM RepairRequest r
                    JOIN r.tags t
                    WHERE LOWER(t) = LOWER(:tag)
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT r)
                    FROM RepairRequest r
                    JOIN r.tags t
                    WHERE LOWER(t) = LOWER(:tag)
                    """
    )
    Page<RepairRequest> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    Page<RepairRequest> findByOwner_Id(Long ownerId, Pageable pageable);
}
