package com.campus.repair.controller;

import com.campus.repair.entity.Room;
import com.campus.repair.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rooms")
@CrossOrigin
public class RoomController {
    
    @Autowired
    private RoomRepository roomRepository;
    
    @GetMapping
    public ResponseEntity<List<Room>> getAllRooms() {
        return ResponseEntity.ok(roomRepository.findAll());
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Room> getRoomById(@PathVariable Long id) {
        return roomRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/buildings")
    public ResponseEntity<List<String>> getBuildings() {
        List<String> buildings = roomRepository.findAllBuildings();
        return ResponseEntity.ok(buildings);
    }
    
    @GetMapping("/floors")
    public ResponseEntity<List<String>> getFloorsByBuilding(@RequestParam String building) {
        List<String> floors = roomRepository.findFloorsByBuilding(building);
        return ResponseEntity.ok(floors);
    }
    
    @GetMapping("/list")
    public ResponseEntity<List<Room>> getRoomsByBuildingAndFloor(
            @RequestParam String building, 
            @RequestParam String floor) {
        List<Room> rooms = roomRepository.findByBuildingAndFloor(building, floor);
        return ResponseEntity.ok(rooms);
    }
    
    @GetMapping("/building/{building}")
    public ResponseEntity<List<Room>> getRoomsByBuilding(@PathVariable String building) {
        List<Room> rooms = roomRepository.findByBuilding(building);
        return ResponseEntity.ok(rooms);
    }
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Room> createRoom(@RequestBody Room room) {
        Optional<Room> existing = roomRepository.findByBuildingAndFloorAndRoomNumber(
                room.getBuilding(), room.getFloor(), room.getRoomNumber());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("该房间已存在");
        }
        
        Room saved = roomRepository.save(room);
        return ResponseEntity.ok(saved);
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Room> updateRoom(@PathVariable Long id, @RequestBody Room roomDetails) {
        return roomRepository.findById(id)
                .map(room -> {
                    room.setBuilding(roomDetails.getBuilding());
                    room.setFloor(roomDetails.getFloor());
                    room.setRoomNumber(roomDetails.getRoomNumber());
                    room.setRoomName(roomDetails.getRoomName());
                    room.setDepartment(roomDetails.getDepartment());
                    room.setDescription(roomDetails.getDescription());
                    room.setEnabled(roomDetails.getEnabled());
                    return ResponseEntity.ok(roomRepository.save(room));
                })
                .orElse(ResponseEntity.notFound().build());
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        return roomRepository.findById(id)
                .map(room -> {
                    roomRepository.delete(room);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRooms", roomRepository.count());
        
        List<String> buildings = roomRepository.findAllBuildings();
        stats.put("totalBuildings", buildings.size());
        
        Map<String, Long> buildingRoomCounts = new HashMap<>();
        for (String building : buildings) {
            buildingRoomCounts.put(building, roomRepository.countByBuilding(building));
        }
        stats.put("buildingRoomCounts", buildingRoomCounts);
        
        return ResponseEntity.ok(stats);
    }
}
