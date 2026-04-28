package com.campus.repair.repository;

import com.campus.repair.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    
    Optional<Room> findByBuildingAndFloorAndRoomNumber(String building, String floor, String roomNumber);
    
    List<Room> findByBuilding(String building);
    
    List<Room> findByDepartment(String department);
    
    @Query("SELECT DISTINCT r.building FROM Room r ORDER BY r.building")
    List<String> findAllBuildings();
    
    @Query("SELECT DISTINCT r.floor FROM Room r WHERE r.building = :building ORDER BY r.floor")
    List<String> findFloorsByBuilding(@Param("building") String building);
    
    @Query("SELECT r FROM Room r WHERE r.building = :building AND r.floor = :floor ORDER BY r.roomNumber")
    List<Room> findByBuildingAndFloor(@Param("building") String building, @Param("floor") String floor);
    
    @Query("SELECT COUNT(r) FROM Room r WHERE r.building = :building")
    long countByBuilding(@Param("building") String building);
}
