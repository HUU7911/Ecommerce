# Run All Test Project

```bash
mvn clean test
```

# Test Cart

## Service
```bash
mvn -Dtest=CartServiceTest test
```

## Controller

```bash
mvn -Dtest=CartControllerTest clean test
```

# Test Order
## Service
```bash
mvn -Dtest=OrderCalculationServiceTest test
```

```bash
mvn -Dtest=OrderInventoryServiceTest test
```

```bash
mvn -Dtest=OrderStatusServiceTest test
```

```bash
mvn -Dtest=OrderServiceTest test
```
## Controller
```bash
mvn -Dtest=OrderControllerTest test

```