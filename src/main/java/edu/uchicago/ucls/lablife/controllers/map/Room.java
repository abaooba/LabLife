package edu.uchicago.ucls.lablife.controllers.map;

public class Room {
    public final int     id;
    public final String  name;
    public final String  roomNumber;
    public final String  building;
    public final Integer floor;
    public final String  category;
    public final String  subject;
    public final String  description;
    public final String  photoPath;
    public final String  panoramaPath;
    public final Double  mapX;
    public final Double  mapY;

    public Room(int id, String name, String roomNumber, String building, Integer floor,
                String category, String subject, String description, String photoPath,
                String panoramaPath, Double mapX, Double mapY) {
        this.id           = id;
        this.name         = name;
        this.roomNumber   = roomNumber;
        this.building     = building;
        this.floor        = floor;
        this.category     = category;
        this.subject      = subject;
        this.description  = description;
        this.photoPath    = photoPath;
        this.panoramaPath = panoramaPath;
        this.mapX         = mapX;
        this.mapY         = mapY;
    }
}
