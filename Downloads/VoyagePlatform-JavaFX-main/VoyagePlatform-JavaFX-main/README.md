# VoyagePlatform — JavaFX Back Office

Projet académique ESPRIT — Module Transport (Siwar Khalfaoui)

## Stack
- Java 21 + JavaFX 21
- MySQL (JDBC direct, no ORM)
- Maven

## Setup
1. Clone the repo
2. Copy `config.example.properties` → `config.properties`
3. Fill in your MySQL credentials in `config.properties`
4. Run: `mvn clean javafx:run`


## Adding a new module 
1. Create `YourEntity extends BaseEntity`
2. Create `YourService implements IService<YourEntity>`
3. Create `YourList.fxml` + `YourForm.fxml` in `resources/tn/esprit/`
4. The sidebar placeholder is already waiting for your FXML

## Transport module features
- Full CRUD with field-level validation
- Uniqueness check (company + departure + arrival)
- Schedule management per transport
- Search, filter, sort
- Statistics dashboard (KPI cards + progress bars)