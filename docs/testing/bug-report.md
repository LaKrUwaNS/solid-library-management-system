# Known Defects & Observations

| ID | Severity | Area | Description | Status |
| :--- | :--- | :--- | :--- | :--- |
| NOTE-01 | Low | Build (`BookController.java`) | Minor `javac` warning: `uses unchecked or unsafe operations` on `TableView.getColumns().addAll(...)` | Open (cosmetic) |
| NOTE-02 | Info | Testing (Mockito / JDK 26) | Mockito dynamic self-attach warning printed by JDK 26 during unit tests | Open (informational) |
| NOTE-03 | Info | Logo Asset | No reference image was attached in the prompt; current minimal green-and-white vector logo (`library-logo.svg` + `LogoView.java`) is in place | Awaiting reference image if custom replacement is desired |
| NOTE-04 | Info | E2E / UI | Full interactive GUI walkthrough (`mvn javafx:run`) requires manual execution on a desktop display | Manual check pending |
