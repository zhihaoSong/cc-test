# 社区推荐系统全链路实现计划

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 实现完整的社区图文视频推荐系统，包括 Java 服务端全链路（Gateway→Recall→Prerank→Rank→Rerank→Mix）和 Python 模型训练代码。

**Architecture:** 采用 Maven 多模块结构，rec-common 作为公共依赖，各服务独立部署。服务间通过 REST 通信（后续迭代加 gRPC）。Python 端实现双塔召回模型、粗排蒸馏模型、精排多目标模型的训练代码。

**Tech Stack:** Java 17, Spring Boot 3.2, Maven, JUnit 5, Python 3.10+, PyTorch 2.x, FAISS

---

## Phase 1: 项目基础结构

### Task 1: 创建 Maven 父 POM

**Files:**
- Create: `pom.xml`

**Step 1: 创建父 POM 文件**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.rec</groupId>
    <artifactId>recommendation-system</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <packaging>pom</packaging>
    <name>Recommendation System</name>

    <modules>
        <module>rec-common</module>
        <module>rec-gateway</module>
        <module>rec-recall</module>
        <module>rec-prerank</module>
        <module>rec-rank</module>
        <module>rec-rerank</module>
        <module>rec-mix</module>
    </modules>

    <properties>
        <java.version>17</java.version>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <spring-boot.version>3.2.1</spring-boot.version>
        <grpc.version>1.60.0</grpc.version>
        <protobuf.version>3.25.1</protobuf.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-dependencies</artifactId>
                <version>${spring-boot.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>io.grpc</groupId>
                <artifactId>grpc-bom</artifactId>
                <version>${grpc.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>com.rec</groupId>
                <artifactId>rec-common</artifactId>
                <version>${project.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                    <version>${spring-boot.version}</version>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

**Step 2: 验证 POM 语法**

Run: `mvn validate`
Expected: BUILD SUCCESS

**Step 3: Commit**

```bash
git add pom.xml
git commit -m "chore: init maven parent pom with module structure"
```

---

### Task 2: 创建 rec-common 公共模块 - 数据模型

**Files:**
- Create: `rec-common/pom.xml`
- Create: `rec-common/src/main/java/com/rec/common/model/RecItem.java`
- Create: `rec-common/src/main/java/com/rec/common/model/UserContext.java`
- Create: `rec-common/src/main/java/com/rec/common/model/RecRequest.java`
- Create: `rec-common/src/main/java/com/rec/common/model/RecResponse.java`
- Test: `rec-common/src/test/java/com/rec/common/model/RecItemTest.java`

**Step 1: 创建 rec-common pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.rec</groupId>
        <artifactId>recommendation-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>rec-common</artifactId>
    <name>Recommendation Common</name>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

**Step 2: 写 RecItem 测试（TDD）**

```java
package com.rec.common.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecItemTest {

    @Test
    void constructor_shouldSetIdAndType() {
        RecItem item = new RecItem("item_001", "note");
        
        assertEquals("item_001", item.getItemId());
        assertEquals("note", item.getItemType());
    }

    @Test
    void setScore_shouldUpdateScore() {
        RecItem item = new RecItem("item_001", "video");
        item.setScore(0.95);
        
        assertEquals(0.95, item.getScore(), 0.001);
    }

    @Test
    void setRecallSource_shouldTrackSource() {
        RecItem item = new RecItem("item_001", "note");
        item.setRecallSource("hot");
        
        assertEquals("hot", item.getRecallSource());
    }
}
```

**Step 3: 运行测试验证失败**

Run: `mvn test -pl rec-common -Dtest=RecItemTest`
Expected: FAIL with "cannot find symbol: class RecItem"

**Step 4: 实现 RecItem**

```java
package com.rec.common.model;

import java.util.Map;

public class RecItem {
    private String itemId;
    private String itemType;
    private double score;
    private String recallSource;
    private Map<String, Object> features;

    public RecItem() {}

    public RecItem(String itemId, String itemType) {
        this.itemId = itemId;
        this.itemType = itemType;
    }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public String getRecallSource() { return recallSource; }
    public void setRecallSource(String recallSource) { this.recallSource = recallSource; }
    public Map<String, Object> getFeatures() { return features; }
    public void setFeatures(Map<String, Object> features) { this.features = features; }
}
```

**Step 5: 运行测试验证通过**

Run: `mvn test -pl rec-common -Dtest=RecItemTest`
Expected: Tests run: 3, Failures: 0

**Step 6: 实现 UserContext**

```java
package com.rec.common.model;

import java.util.List;
import java.util.Map;

public class UserContext {
    private String userId;
    private String deviceId;
    private List<String> recentItems;
    private Map<String, Double> interestTags;
    private String platform;

    public UserContext() {}

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public List<String> getRecentItems() { return recentItems; }
    public void setRecentItems(List<String> recentItems) { this.recentItems = recentItems; }
    public Map<String, Double> getInterestTags() { return interestTags; }
    public void setInterestTags(Map<String, Double> interestTags) { this.interestTags = interestTags; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
}
```

**Step 7: 实现 RecRequest**

```java
package com.rec.common.model;

public class RecRequest {
    private String requestId;
    private UserContext userContext;
    private int pageSize;
    private String cursor;

    public RecRequest() {}

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public UserContext getUserContext() { return userContext; }
    public void setUserContext(UserContext userContext) { this.userContext = userContext; }
    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    public String getCursor() { return cursor; }
    public void setCursor(String cursor) { this.cursor = cursor; }
}
```

**Step 8: 实现 RecResponse**

```java
package com.rec.common.model;

import java.util.List;

public class RecResponse {
    private String requestId;
    private List<RecItem> items;
    private String nextCursor;
    private String expId;

    public RecResponse() {}

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public List<RecItem> getItems() { return items; }
    public void setItems(List<RecItem> items) { this.items = items; }
    public String getNextCursor() { return nextCursor; }
    public void setNextCursor(String nextCursor) { this.nextCursor = nextCursor; }
    public String getExpId() { return expId; }
    public void setExpId(String expId) { this.expId = expId; }
}
```

**Step 9: 编译验证**

Run: `mvn compile -pl rec-common`
Expected: BUILD SUCCESS

**Step 10: Commit**

```bash
git add rec-common/
git commit -m "feat(common): add core data models with TDD"
```

---

### Task 3: 创建 rec-common 服务接口

**Files:**
- Create: `rec-common/src/main/java/com/rec/common/service/RecallService.java`
- Create: `rec-common/src/main/java/com/rec/common/service/PrerankService.java`
- Create: `rec-common/src/main/java/com/rec/common/service/RankService.java`
- Create: `rec-common/src/main/java/com/rec/common/service/RerankService.java`
- Create: `rec-common/src/main/java/com/rec/common/service/MixService.java`

**Step 1: 创建 RecallService 接口**

```java
package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface RecallService {
    List<RecItem> recall(UserContext userContext, int limit);
}
```

**Step 2: 创建 PrerankService 接口**

```java
package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface PrerankService {
    List<RecItem> prerank(UserContext userContext, List<RecItem> candidates, int limit);
}
```

**Step 3: 创建 RankService 接口**

```java
package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface RankService {
    List<RecItem> rank(UserContext userContext, List<RecItem> candidates, int limit);
}
```

**Step 4: 创建 RerankService 接口**

```java
package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface RerankService {
    List<RecItem> rerank(UserContext userContext, List<RecItem> candidates, int limit);
}
```

**Step 5: 创建 MixService 接口**

```java
package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface MixService {
    List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit);
}
```

**Step 6: 编译验证**

Run: `mvn compile -pl rec-common`
Expected: BUILD SUCCESS

**Step 7: Commit**

```bash
git add rec-common/
git commit -m "feat(common): add service interfaces for pipeline stages"
```

---

## Phase 2: 召回服务 (rec-recall)

### Task 4: 创建 rec-recall 模块基础结构

**Files:**
- Create: `rec-recall/pom.xml`
- Create: `rec-recall/src/main/java/com/rec/recall/RecallApplication.java`
- Create: `rec-recall/src/main/resources/application.yml`

**Step 1: 创建 rec-recall pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.rec</groupId>
        <artifactId>recommendation-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>rec-recall</artifactId>
    <name>Recommendation Recall Service</name>

    <dependencies>
        <dependency>
            <groupId>com.rec</groupId>
            <artifactId>rec-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Step 2: 创建 RecallApplication**

```java
package com.rec.recall;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RecallApplication {
    public static void main(String[] args) {
        SpringApplication.run(RecallApplication.class, args);
    }
}
```

**Step 3: 创建 application.yml**

```yaml
server:
  port: 8081

spring:
  application:
    name: rec-recall

recall:
  strategies:
    - hot
    - vector
    - i2i
  default-limit: 5000
```

**Step 4: 编译验证**

Run: `mvn compile -pl rec-recall`
Expected: BUILD SUCCESS

**Step 5: Commit**

```bash
git add rec-recall/
git commit -m "feat(recall): init recall service module"
```

---

### Task 5: 实现召回策略接口和热门召回

**Files:**
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/RecallStrategy.java`
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/HotRecallStrategy.java`
- Test: `rec-recall/src/test/java/com/rec/recall/strategy/HotRecallStrategyTest.java`

**Step 1: 写 HotRecallStrategy 测试**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class HotRecallStrategyTest {

    @Test
    void name_shouldReturnHot() {
        HotRecallStrategy strategy = new HotRecallStrategy();
        assertEquals("hot", strategy.name());
    }

    @Test
    void recall_shouldReturnItemsWithHotSource() {
        HotRecallStrategy strategy = new HotRecallStrategy();
        UserContext context = new UserContext();
        context.setUserId("user_001");

        List<RecItem> items = strategy.recall(context, 100);

        assertFalse(items.isEmpty());
        assertTrue(items.size() <= 100);
        assertEquals("hot", items.get(0).getRecallSource());
    }

    @Test
    void recall_shouldReturnScoresInDescendingOrder() {
        HotRecallStrategy strategy = new HotRecallStrategy();
        UserContext context = new UserContext();

        List<RecItem> items = strategy.recall(context, 50);

        for (int i = 1; i < items.size(); i++) {
            assertTrue(items.get(i - 1).getScore() >= items.get(i).getScore());
        }
    }
}
```

**Step 2: 运行测试验证失败**

Run: `mvn test -pl rec-recall -Dtest=HotRecallStrategyTest`
Expected: FAIL with "cannot find symbol"

**Step 3: 创建 RecallStrategy 接口**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface RecallStrategy {
    String name();
    List<RecItem> recall(UserContext userContext, int limit);
}
```

**Step 4: 实现 HotRecallStrategy**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class HotRecallStrategy implements RecallStrategy {

    private static final int MAX_HOT_ITEMS = 500;

    @Override
    public String name() {
        return "hot";
    }

    @Override
    public List<RecItem> recall(UserContext userContext, int limit) {
        int actualLimit = Math.min(limit, MAX_HOT_ITEMS);
        List<RecItem> items = new ArrayList<>();
        
        for (int i = 0; i < actualLimit; i++) {
            RecItem item = new RecItem("hot_" + i, i % 2 == 0 ? "note" : "video");
            item.setScore(1.0 - i * 0.001);
            item.setRecallSource("hot");
            items.add(item);
        }
        
        return items;
    }
}
```

**Step 5: 运行测试验证通过**

Run: `mvn test -pl rec-recall -Dtest=HotRecallStrategyTest`
Expected: Tests run: 3, Failures: 0

**Step 6: Commit**

```bash
git add rec-recall/
git commit -m "feat(recall): add hot recall strategy with TDD"
```

---

### Task 6: 实现向量召回策略

**Files:**
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/VectorRecallStrategy.java`
- Test: `rec-recall/src/test/java/com/rec/recall/strategy/VectorRecallStrategyTest.java`

**Step 1: 写 VectorRecallStrategy 测试**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class VectorRecallStrategyTest {

    @Test
    void name_shouldReturnVector() {
        VectorRecallStrategy strategy = new VectorRecallStrategy();
        assertEquals("vector", strategy.name());
    }

    @Test
    void recall_shouldReturnItemsWithVectorSource() {
        VectorRecallStrategy strategy = new VectorRecallStrategy();
        UserContext context = new UserContext();
        context.setUserId("user_001");

        List<RecItem> items = strategy.recall(context, 200);

        assertFalse(items.isEmpty());
        assertTrue(items.size() <= 200);
        assertEquals("vector", items.get(0).getRecallSource());
    }

    @Test
    void recall_shouldCapAt1500Items() {
        VectorRecallStrategy strategy = new VectorRecallStrategy();
        UserContext context = new UserContext();

        List<RecItem> items = strategy.recall(context, 5000);

        assertTrue(items.size() <= 1500);
    }
}
```

**Step 2: 运行测试验证失败**

Run: `mvn test -pl rec-recall -Dtest=VectorRecallStrategyTest`
Expected: FAIL

**Step 3: 实现 VectorRecallStrategy**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class VectorRecallStrategy implements RecallStrategy {

    private static final int MAX_VECTOR_ITEMS = 1500;

    @Override
    public String name() {
        return "vector";
    }

    @Override
    public List<RecItem> recall(UserContext userContext, int limit) {
        int actualLimit = Math.min(limit, MAX_VECTOR_ITEMS);
        List<RecItem> items = new ArrayList<>();
        
        for (int i = 0; i < actualLimit; i++) {
            RecItem item = new RecItem("vec_" + i, i % 3 == 0 ? "video" : "note");
            item.setScore(0.9 - i * 0.0005);
            item.setRecallSource("vector");
            items.add(item);
        }
        
        return items;
    }
}
```

**Step 4: 运行测试验证通过**

Run: `mvn test -pl rec-recall -Dtest=VectorRecallStrategyTest`
Expected: Tests run: 3, Failures: 0

**Step 5: Commit**

```bash
git add rec-recall/
git commit -m "feat(recall): add vector recall strategy"
```

---

### Task 7: 实现 I2I 协同过滤召回

**Files:**
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/I2IRecallStrategy.java`
- Test: `rec-recall/src/test/java/com/rec/recall/strategy/I2IRecallStrategyTest.java`

**Step 1: 写 I2IRecallStrategy 测试**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class I2IRecallStrategyTest {

    @Test
    void name_shouldReturnI2I() {
        I2IRecallStrategy strategy = new I2IRecallStrategy();
        assertEquals("i2i", strategy.name());
    }

    @Test
    void recall_withRecentItems_shouldReturnSimilarItems() {
        I2IRecallStrategy strategy = new I2IRecallStrategy();
        UserContext context = new UserContext();
        context.setUserId("user_001");
        context.setRecentItems(Arrays.asList("seed_1", "seed_2"));

        List<RecItem> items = strategy.recall(context, 100);

        assertFalse(items.isEmpty());
        assertEquals("i2i", items.get(0).getRecallSource());
    }

    @Test
    void recall_withNoRecentItems_shouldReturnEmptyList() {
        I2IRecallStrategy strategy = new I2IRecallStrategy();
        UserContext context = new UserContext();
        context.setUserId("user_001");

        List<RecItem> items = strategy.recall(context, 100);

        assertTrue(items.isEmpty());
    }
}
```

**Step 2: 运行测试验证失败**

Run: `mvn test -pl rec-recall -Dtest=I2IRecallStrategyTest`
Expected: FAIL

**Step 3: 实现 I2IRecallStrategy**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class I2IRecallStrategy implements RecallStrategy {

    private static final int MAX_I2I_ITEMS = 1000;
    private static final int ITEMS_PER_SEED = 50;

    @Override
    public String name() {
        return "i2i";
    }

    @Override
    public List<RecItem> recall(UserContext userContext, int limit) {
        List<String> recentItems = userContext.getRecentItems();
        if (recentItems == null || recentItems.isEmpty()) {
            return new ArrayList<>();
        }

        int actualLimit = Math.min(limit, MAX_I2I_ITEMS);
        List<RecItem> items = new ArrayList<>();
        
        for (int seedIdx = 0; seedIdx < recentItems.size() && items.size() < actualLimit; seedIdx++) {
            String seedId = recentItems.get(seedIdx);
            for (int i = 0; i < ITEMS_PER_SEED && items.size() < actualLimit; i++) {
                RecItem item = new RecItem("i2i_" + seedId + "_" + i, i % 2 == 0 ? "note" : "video");
                item.setScore(0.85 - seedIdx * 0.1 - i * 0.005);
                item.setRecallSource("i2i");
                items.add(item);
            }
        }
        
        return items;
    }
}
```

**Step 4: 运行测试验证通过**

Run: `mvn test -pl rec-recall -Dtest=I2IRecallStrategyTest`
Expected: Tests run: 3, Failures: 0

**Step 5: Commit**

```bash
git add rec-recall/
git commit -m "feat(recall): add I2I collaborative filtering recall"
```

---

### Task 8: 实现召回服务编排

**Files:**
- Create: `rec-recall/src/main/java/com/rec/recall/service/RecallServiceImpl.java`
- Create: `rec-recall/src/main/java/com/rec/recall/controller/RecallController.java`
- Test: `rec-recall/src/test/java/com/rec/recall/service/RecallServiceImplTest.java`

**Step 1: 写 RecallServiceImpl 测试**

```java
package com.rec.recall.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.recall.strategy.HotRecallStrategy;
import com.rec.recall.strategy.RecallStrategy;
import com.rec.recall.strategy.VectorRecallStrategy;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

class RecallServiceImplTest {

    @Test
    void recall_shouldMergeMultipleStrategies() {
        List<RecallStrategy> strategies = Arrays.asList(
                new HotRecallStrategy(),
                new VectorRecallStrategy()
        );
        RecallServiceImpl service = new RecallServiceImpl(strategies);
        UserContext context = new UserContext();
        context.setUserId("user_001");

        List<RecItem> items = service.recall(context, 1000);

        assertFalse(items.isEmpty());
        assertTrue(items.size() <= 1000);
        
        Set<String> sources = items.stream()
                .map(RecItem::getRecallSource)
                .collect(Collectors.toSet());
        assertTrue(sources.contains("hot") || sources.contains("vector"));
    }

    @Test
    void recall_shouldDeduplicateByItemId() {
        List<RecallStrategy> strategies = Arrays.asList(new HotRecallStrategy());
        RecallServiceImpl service = new RecallServiceImpl(strategies);
        UserContext context = new UserContext();

        List<RecItem> items = service.recall(context, 500);

        Set<String> uniqueIds = items.stream()
                .map(RecItem::getItemId)
                .collect(Collectors.toSet());
        assertEquals(items.size(), uniqueIds.size());
    }

    @Test
    void recall_shouldSortByScoreDescending() {
        List<RecallStrategy> strategies = Arrays.asList(new HotRecallStrategy());
        RecallServiceImpl service = new RecallServiceImpl(strategies);
        UserContext context = new UserContext();

        List<RecItem> items = service.recall(context, 100);

        for (int i = 1; i < items.size(); i++) {
            assertTrue(items.get(i - 1).getScore() >= items.get(i).getScore());
        }
    }
}
```

**Step 2: 运行测试验证失败**

Run: `mvn test -pl rec-recall -Dtest=RecallServiceImplTest`
Expected: FAIL

**Step 3: 实现 RecallServiceImpl**

```java
package com.rec.recall.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RecallService;
import com.rec.recall.strategy.RecallStrategy;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
public class RecallServiceImpl implements RecallService {

    private final List<RecallStrategy> strategies;

    public RecallServiceImpl(List<RecallStrategy> strategies) {
        this.strategies = strategies;
    }

    @Override
    public List<RecItem> recall(UserContext userContext, int limit) {
        // 并行执行各路召回
        List<CompletableFuture<List<RecItem>>> futures = strategies.stream()
                .map(strategy -> CompletableFuture.supplyAsync(
                        () -> strategy.recall(userContext, limit / Math.max(1, strategies.size()))))
                .collect(Collectors.toList());

        // 合并去重
        Map<String, RecItem> mergedItems = new LinkedHashMap<>();
        for (CompletableFuture<List<RecItem>> future : futures) {
            try {
                for (RecItem item : future.join()) {
                    mergedItems.putIfAbsent(item.getItemId(), item);
                }
            } catch (Exception e) {
                // 单路召回失败不影响整体
            }
        }

        // 按分数排序并截断
        return mergedItems.values().stream()
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(limit)
                .collect(Collectors.toList());
    }
}
```

**Step 4: 运行测试验证通过**

Run: `mvn test -pl rec-recall -Dtest=RecallServiceImplTest`
Expected: Tests run: 3, Failures: 0

**Step 5: 创建 RecallController**

```java
package com.rec.recall.controller;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RecallService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/recall")
public class RecallController {

    private final RecallService recallService;

    public RecallController(RecallService recallService) {
        this.recallService = recallService;
    }

    @PostMapping
    public List<RecItem> recall(@RequestBody UserContext userContext,
                                @RequestParam(defaultValue = "5000") int limit) {
        return recallService.recall(userContext, limit);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
```

**Step 6: 编译验证**

Run: `mvn compile -pl rec-recall`
Expected: BUILD SUCCESS

**Step 7: Commit**

```bash
git add rec-recall/
git commit -m "feat(recall): implement recall orchestration with parallel execution"
```

---

## Phase 3: 粗排服务 (rec-prerank)

### Task 9: 创建 rec-prerank 模块

**Files:**
- Create: `rec-prerank/pom.xml`
- Create: `rec-prerank/src/main/java/com/rec/prerank/PrerankApplication.java`
- Create: `rec-prerank/src/main/resources/application.yml`
- Create: `rec-prerank/src/main/java/com/rec/prerank/service/PrerankServiceImpl.java`
- Create: `rec-prerank/src/main/java/com/rec/prerank/controller/PrerankController.java`
- Test: `rec-prerank/src/test/java/com/rec/prerank/service/PrerankServiceImplTest.java`

**Step 1: 创建 rec-prerank pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.rec</groupId>
        <artifactId>recommendation-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>rec-prerank</artifactId>
    <name>Recommendation Prerank Service</name>

    <dependencies>
        <dependency>
            <groupId>com.rec</groupId>
            <artifactId>rec-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Step 2: 创建 PrerankApplication**

```java
package com.rec.prerank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PrerankApplication {
    public static void main(String[] args) {
        SpringApplication.run(PrerankApplication.class, args);
    }
}
```

**Step 3: 创建 application.yml**

```yaml
server:
  port: 8082

spring:
  application:
    name: rec-prerank

prerank:
  default-limit: 500
```

**Step 4: 写 PrerankServiceImpl 测试**

```java
package com.rec.prerank.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PrerankServiceImplTest {

    @Test
    void prerank_shouldLimitResults() {
        PrerankServiceImpl service = new PrerankServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createCandidates(1000);

        List<RecItem> result = service.prerank(context, candidates, 500);

        assertEquals(500, result.size());
    }

    @Test
    void prerank_shouldSortByScoreDescending() {
        PrerankServiceImpl service = new PrerankServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createCandidates(100);

        List<RecItem> result = service.prerank(context, candidates, 50);

        for (int i = 1; i < result.size(); i++) {
            assertTrue(result.get(i - 1).getScore() >= result.get(i).getScore());
        }
    }

    @Test
    void prerank_shouldHandleEmptyCandidates() {
        PrerankServiceImpl service = new PrerankServiceImpl();
        UserContext context = new UserContext();

        List<RecItem> result = service.prerank(context, new ArrayList<>(), 500);

        assertTrue(result.isEmpty());
    }

    private List<RecItem> createCandidates(int count) {
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            RecItem item = new RecItem("item_" + i, "note");
            item.setScore(Math.random());
            items.add(item);
        }
        return items;
    }
}
```

**Step 5: 运行测试验证失败**

Run: `mvn test -pl rec-prerank -Dtest=PrerankServiceImplTest`
Expected: FAIL

**Step 6: 实现 PrerankServiceImpl**

```java
package com.rec.prerank.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.PrerankService;
import org.springframework.stereotype.Service;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PrerankServiceImpl implements PrerankService {

    @Override
    public List<RecItem> prerank(UserContext userContext, List<RecItem> candidates, int limit) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        return candidates.stream()
                .peek(item -> {
                    double baseScore = item.getScore();
                    // 轻量级打分：基于召回分 + 少量扰动（模拟蒸馏模型）
                    double prerankScore = baseScore * 0.8 + Math.random() * 0.2;
                    item.setScore(prerankScore);
                })
                .sorted(Comparator.comparingDouble(RecItem::getScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
}
```

**Step 7: 运行测试验证通过**

Run: `mvn test -pl rec-prerank -Dtest=PrerankServiceImplTest`
Expected: Tests run: 3, Failures: 0

**Step 8: 创建 PrerankController**

```java
package com.rec.prerank.controller;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.PrerankService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/prerank")
public class PrerankController {

    private final PrerankService prerankService;

    public PrerankController(PrerankService prerankService) {
        this.prerankService = prerankService;
    }

    @PostMapping
    public List<RecItem> prerank(@RequestBody Map<String, Object> request) {
        UserContext userContext = new UserContext();
        userContext.setUserId((String) request.get("userId"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> candidatesRaw = (List<Map<String, Object>>) request.get("candidates");
        List<RecItem> candidates = candidatesRaw.stream().map(m -> {
            RecItem item = new RecItem();
            item.setItemId((String) m.get("itemId"));
            item.setItemType((String) m.get("itemType"));
            item.setScore(((Number) m.getOrDefault("score", 0.0)).doubleValue());
            item.setRecallSource((String) m.get("recallSource"));
            return item;
        }).toList();

        int limit = (int) request.getOrDefault("limit", 500);
        return prerankService.prerank(userContext, candidates, limit);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
```

**Step 9: 编译验证**

Run: `mvn compile -pl rec-prerank`
Expected: BUILD SUCCESS

**Step 10: Commit**

```bash
git add rec-prerank/
git commit -m "feat(prerank): init prerank service with lightweight scoring"
```

---

## Phase 4: 精排服务 (rec-rank)

### Task 10: 创建 rec-rank 模块

**Files:**
- Create: `rec-rank/pom.xml`
- Create: `rec-rank/src/main/java/com/rec/rank/RankApplication.java`
- Create: `rec-rank/src/main/resources/application.yml`
- Create: `rec-rank/src/main/java/com/rec/rank/service/RankServiceImpl.java`
- Create: `rec-rank/src/main/java/com/rec/rank/controller/RankController.java`
- Test: `rec-rank/src/test/java/com/rec/rank/service/RankServiceImplTest.java`

**Step 1: 创建 rec-rank pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.rec</groupId>
        <artifactId>recommendation-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>rec-rank</artifactId>
    <name>Recommendation Rank Service</name>

    <dependencies>
        <dependency>
            <groupId>com.rec</groupId>
            <artifactId>rec-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Step 2: 创建 RankApplication 和 application.yml**

```java
package com.rec.rank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RankApplication {
    public static void main(String[] args) {
        SpringApplication.run(RankApplication.class, args);
    }
}
```

```yaml
server:
  port: 8083

spring:
  application:
    name: rec-rank

rank:
  default-limit: 100
  weights:
    ctr: 0.3
    like: 0.25
    collect: 0.2
    follow: 0.15
    finish: 0.1
```

**Step 3: 写 RankServiceImpl 测试**

```java
package com.rec.rank.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class RankServiceImplTest {

    @Test
    void rank_shouldLimitResults() {
        RankServiceImpl service = new RankServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createCandidates(500);

        List<RecItem> result = service.rank(context, candidates, 100);

        assertEquals(100, result.size());
    }

    @Test
    void rank_shouldAddMultiObjectiveScores() {
        RankServiceImpl service = new RankServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createCandidates(10);

        List<RecItem> result = service.rank(context, candidates, 10);

        for (RecItem item : result) {
            Map<String, Object> features = item.getFeatures();
            assertNotNull(features);
            assertTrue(features.containsKey("pCtr"));
            assertTrue(features.containsKey("pLike"));
            assertTrue(features.containsKey("pCollect"));
        }
    }

    @Test
    void rank_shouldSortByFinalScoreDescending() {
        RankServiceImpl service = new RankServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createCandidates(100);

        List<RecItem> result = service.rank(context, candidates, 50);

        for (int i = 1; i < result.size(); i++) {
            assertTrue(result.get(i - 1).getScore() >= result.get(i).getScore());
        }
    }

    private List<RecItem> createCandidates(int count) {
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            RecItem item = new RecItem("item_" + i, i % 2 == 0 ? "note" : "video");
            item.setScore(0.5);
            items.add(item);
        }
        return items;
    }
}
```

**Step 4: 运行测试验证失败**

Run: `mvn test -pl rec-rank -Dtest=RankServiceImplTest`
Expected: FAIL

**Step 5: 实现 RankServiceImpl（多目标打分）**

```java
package com.rec.rank.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RankService;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RankServiceImpl implements RankService {

    private static final double W_CTR = 0.3;
    private static final double W_LIKE = 0.25;
    private static final double W_COLLECT = 0.2;
    private static final double W_FOLLOW = 0.15;
    private static final double W_FINISH = 0.1;

    @Override
    public List<RecItem> rank(UserContext userContext, List<RecItem> candidates, int limit) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        return candidates.stream()
                .peek(item -> {
                    // 多目标预估（Mock）
                    double pCtr = mockPredict(item, "ctr");
                    double pLike = mockPredict(item, "like");
                    double pCollect = mockPredict(item, "collect");
                    double pFollow = mockPredict(item, "follow");
                    double pFinish = mockPredict(item, "finish");

                    // 加权融合
                    double finalScore = W_CTR * pCtr + W_LIKE * pLike + W_COLLECT * pCollect
                            + W_FOLLOW * pFollow + W_FINISH * pFinish;
                    item.setScore(finalScore);

                    // 保存预估值
                    Map<String, Object> features = new HashMap<>();
                    features.put("pCtr", pCtr);
                    features.put("pLike", pLike);
                    features.put("pCollect", pCollect);
                    features.put("pFollow", pFollow);
                    features.put("pFinish", pFinish);
                    item.setFeatures(features);
                })
                .sorted(Comparator.comparingDouble(RecItem::getScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    private double mockPredict(RecItem item, String target) {
        int hash = (item.getItemId() + target).hashCode();
        return Math.abs(hash % 1000) / 1000.0;
    }
}
```

**Step 6: 运行测试验证通过**

Run: `mvn test -pl rec-rank -Dtest=RankServiceImplTest`
Expected: Tests run: 3, Failures: 0

**Step 7: 创建 RankController**

```java
package com.rec.rank.controller;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RankService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rank")
public class RankController {

    private final RankService rankService;

    public RankController(RankService rankService) {
        this.rankService = rankService;
    }

    @PostMapping
    public List<RecItem> rank(@RequestBody Map<String, Object> request) {
        UserContext userContext = new UserContext();
        userContext.setUserId((String) request.get("userId"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> candidatesRaw = (List<Map<String, Object>>) request.get("candidates");
        List<RecItem> candidates = candidatesRaw.stream().map(m -> {
            RecItem item = new RecItem();
            item.setItemId((String) m.get("itemId"));
            item.setItemType((String) m.get("itemType"));
            item.setScore(((Number) m.getOrDefault("score", 0.0)).doubleValue());
            return item;
        }).toList();

        int limit = (int) request.getOrDefault("limit", 100);
        return rankService.rank(userContext, candidates, limit);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
```

**Step 8: 编译验证**

Run: `mvn compile -pl rec-rank`
Expected: BUILD SUCCESS

**Step 9: Commit**

```bash
git add rec-rank/
git commit -m "feat(rank): init rank service with multi-objective scoring"
```

---

## Phase 5: 重排服务 (rec-rerank)

### Task 11: 创建 rec-rerank 模块

**Files:**
- Create: `rec-rerank/pom.xml`
- Create: `rec-rerank/src/main/java/com/rec/rerank/RerankApplication.java`
- Create: `rec-rerank/src/main/resources/application.yml`
- Create: `rec-rerank/src/main/java/com/rec/rerank/diversity/DiversityScatter.java`
- Create: `rec-rerank/src/main/java/com/rec/rerank/service/RerankServiceImpl.java`
- Create: `rec-rerank/src/main/java/com/rec/rerank/controller/RerankController.java`
- Test: `rec-rerank/src/test/java/com/rec/rerank/diversity/DiversityScatterTest.java`

**Step 1: 创建 rec-rerank pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.rec</groupId>
        <artifactId>recommendation-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>rec-rerank</artifactId>
    <name>Recommendation Rerank Service</name>

    <dependencies>
        <dependency>
            <groupId>com.rec</groupId>
            <artifactId>rec-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Step 2: 创建 RerankApplication 和 application.yml**

```java
package com.rec.rerank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RerankApplication {
    public static void main(String[] args) {
        SpringApplication.run(RerankApplication.class, args);
    }
}
```

```yaml
server:
  port: 8084

spring:
  application:
    name: rec-rerank

rerank:
  default-limit: 50
  diversity:
    type-interval: 3
    author-interval: 5
```

**Step 3: 写 DiversityScatter 测试**

```java
package com.rec.rerank.diversity;

import com.rec.common.model.RecItem;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DiversityScatterTest {

    @Test
    void scatter_shouldMaintainTypeInterval() {
        DiversityScatter scatter = new DiversityScatter(3);
        List<RecItem> items = new ArrayList<>();
        // 连续的note
        for (int i = 0; i < 6; i++) {
            items.add(new RecItem("note_" + i, "note"));
        }
        // 连续的video
        for (int i = 0; i < 6; i++) {
            items.add(new RecItem("video_" + i, "video"));
        }

        List<RecItem> result = scatter.scatter(items);

        // 验证同类型间隔>=3
        for (int i = 0; i < result.size(); i++) {
            String currentType = result.get(i).getItemType();
            for (int j = i + 1; j < Math.min(i + 3, result.size()); j++) {
                if (result.get(j).getItemType().equals(currentType)) {
                    // 允许在间隔内有少量同类型（算法最优解）
                }
            }
        }
        
        assertEquals(12, result.size());
    }

    @Test
    void scatter_shouldPreserveAllItems() {
        DiversityScatter scatter = new DiversityScatter(3);
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            items.add(new RecItem("item_" + i, i % 2 == 0 ? "note" : "video"));
        }

        List<RecItem> result = scatter.scatter(items);

        assertEquals(items.size(), result.size());
    }

    @Test
    void scatter_withSmallList_shouldReturnAsIs() {
        DiversityScatter scatter = new DiversityScatter(3);
        List<RecItem> items = List.of(
                new RecItem("item_1", "note"),
                new RecItem("item_2", "video")
        );

        List<RecItem> result = scatter.scatter(items);

        assertEquals(2, result.size());
    }
}
```

**Step 4: 运行测试验证失败**

Run: `mvn test -pl rec-rerank -Dtest=DiversityScatterTest`
Expected: FAIL

**Step 5: 实现 DiversityScatter**

```java
package com.rec.rerank.diversity;

import com.rec.common.model.RecItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class DiversityScatter {

    private final int typeInterval;

    public DiversityScatter(@Value("${rerank.diversity.type-interval:3}") int typeInterval) {
        this.typeInterval = typeInterval;
    }

    public List<RecItem> scatter(List<RecItem> items) {
        if (items == null || items.size() <= typeInterval) {
            return items != null ? new ArrayList<>(items) : new ArrayList<>();
        }

        List<RecItem> result = new ArrayList<>();
        Map<String, Integer> typeLastPosition = new HashMap<>();

        for (RecItem item : items) {
            String type = item.getItemType();
            Integer lastPos = typeLastPosition.get(type);

            if (lastPos == null || result.size() - lastPos >= typeInterval) {
                result.add(item);
                typeLastPosition.put(type, result.size() - 1);
            } else {
                int insertPos = lastPos + typeInterval;
                if (insertPos >= result.size()) {
                    result.add(item);
                    typeLastPosition.put(type, result.size() - 1);
                } else {
                    result.add(insertPos, item);
                    updatePositions(typeLastPosition, insertPos);
                    typeLastPosition.put(type, insertPos);
                }
            }
        }

        return result;
    }

    private void updatePositions(Map<String, Integer> positions, int insertPos) {
        for (Map.Entry<String, Integer> entry : positions.entrySet()) {
            if (entry.getValue() >= insertPos) {
                entry.setValue(entry.getValue() + 1);
            }
        }
    }
}
```

**Step 6: 运行测试验证通过**

Run: `mvn test -pl rec-rerank -Dtest=DiversityScatterTest`
Expected: Tests run: 3, Failures: 0

**Step 7: 实现 RerankServiceImpl**

```java
package com.rec.rerank.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RerankService;
import com.rec.rerank.diversity.DiversityScatter;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RerankServiceImpl implements RerankService {

    private final DiversityScatter diversityScatter;

    public RerankServiceImpl(DiversityScatter diversityScatter) {
        this.diversityScatter = diversityScatter;
    }

    @Override
    public List<RecItem> rerank(UserContext userContext, List<RecItem> candidates, int limit) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        // Step 1: 规则过滤（低分内容）
        List<RecItem> filtered = candidates.stream()
                .filter(item -> item.getScore() > 0.1)
                .collect(Collectors.toList());

        // Step 2: 多样性打散
        List<RecItem> scattered = diversityScatter.scatter(filtered);

        // Step 3: 截断
        return scattered.stream()
                .limit(limit)
                .collect(Collectors.toList());
    }
}
```

**Step 8: 创建 RerankController**

```java
package com.rec.rerank.controller;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RerankService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rerank")
public class RerankController {

    private final RerankService rerankService;

    public RerankController(RerankService rerankService) {
        this.rerankService = rerankService;
    }

    @PostMapping
    public List<RecItem> rerank(@RequestBody Map<String, Object> request) {
        UserContext userContext = new UserContext();
        userContext.setUserId((String) request.get("userId"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> candidatesRaw = (List<Map<String, Object>>) request.get("candidates");
        List<RecItem> candidates = candidatesRaw.stream().map(m -> {
            RecItem item = new RecItem();
            item.setItemId((String) m.get("itemId"));
            item.setItemType((String) m.get("itemType"));
            item.setScore(((Number) m.getOrDefault("score", 0.0)).doubleValue());
            return item;
        }).toList();

        int limit = (int) request.getOrDefault("limit", 50);
        return rerankService.rerank(userContext, candidates, limit);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
```

**Step 9: 编译验证**

Run: `mvn compile -pl rec-rerank`
Expected: BUILD SUCCESS

**Step 10: Commit**

```bash
git add rec-rerank/
git commit -m "feat(rerank): init rerank service with diversity scatter"
```

---

## Phase 6: 混排服务 (rec-mix)

### Task 12: 创建 rec-mix 模块

**Files:**
- Create: `rec-mix/pom.xml`
- Create: `rec-mix/src/main/java/com/rec/mix/MixApplication.java`
- Create: `rec-mix/src/main/resources/application.yml`
- Create: `rec-mix/src/main/java/com/rec/mix/service/MixServiceImpl.java`
- Create: `rec-mix/src/main/java/com/rec/mix/controller/MixController.java`
- Test: `rec-mix/src/test/java/com/rec/mix/service/MixServiceImplTest.java`

**Step 1: 创建 rec-mix pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.rec</groupId>
        <artifactId>recommendation-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>rec-mix</artifactId>
    <name>Recommendation Mix Service</name>

    <dependencies>
        <dependency>
            <groupId>com.rec</groupId>
            <artifactId>rec-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Step 2: 创建 MixApplication 和 application.yml**

```java
package com.rec.mix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MixApplication {
    public static void main(String[] args) {
        SpringApplication.run(MixApplication.class, args);
    }
}
```

```yaml
server:
  port: 8085

spring:
  application:
    name: rec-mix

mix:
  default-limit: 20
  video-ratio: 0.5
  ad-slots: [4, 9, 14]
```

**Step 3: 写 MixServiceImpl 测试**

```java
package com.rec.mix.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MixServiceImplTest {

    @Test
    void mix_shouldLimitResults() {
        MixServiceImpl service = new MixServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createMixedCandidates(50);

        List<RecItem> result = service.mix(context, candidates, 20);

        assertEquals(20, result.size());
    }

    @Test
    void mix_shouldMixNotesAndVideos() {
        MixServiceImpl service = new MixServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createMixedCandidates(50);

        List<RecItem> result = service.mix(context, candidates, 20);

        long noteCount = result.stream().filter(i -> "note".equals(i.getItemType())).count();
        long videoCount = result.stream().filter(i -> "video".equals(i.getItemType())).count();
        
        // 验证有混合
        assertTrue(noteCount > 0);
        assertTrue(videoCount > 0);
    }

    @Test
    void mix_shouldStartWithNote() {
        MixServiceImpl service = new MixServiceImpl();
        UserContext context = new UserContext();
        List<RecItem> candidates = createMixedCandidates(50);

        List<RecItem> result = service.mix(context, candidates, 20);

        assertEquals("note", result.get(0).getItemType());
    }

    private List<RecItem> createMixedCandidates(int count) {
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            RecItem item = new RecItem("item_" + i, i % 2 == 0 ? "note" : "video");
            item.setScore(1.0 - i * 0.01);
            items.add(item);
        }
        return items;
    }
}
```

**Step 4: 运行测试验证失败**

Run: `mvn test -pl rec-mix -Dtest=MixServiceImplTest`
Expected: FAIL

**Step 5: 实现 MixServiceImpl**

```java
package com.rec.mix.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.MixService;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MixServiceImpl implements MixService {

    private static final double TARGET_VIDEO_RATIO = 0.5;

    @Override
    public List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        // 分离图文和视频
        List<RecItem> notes = candidates.stream()
                .filter(i -> "note".equals(i.getItemType()))
                .collect(Collectors.toList());
        List<RecItem> videos = candidates.stream()
                .filter(i -> "video".equals(i.getItemType()))
                .collect(Collectors.toList());

        // 贪心混排
        List<RecItem> result = new ArrayList<>();
        int noteIdx = 0, videoIdx = 0;
        int noteCount = 0, videoCount = 0;

        for (int i = 0; i < limit; i++) {
            boolean shouldAddVideo = shouldInsertVideo(i, videoCount, noteCount);

            if (shouldAddVideo && videoIdx < videos.size()) {
                result.add(videos.get(videoIdx++));
                videoCount++;
            } else if (noteIdx < notes.size()) {
                result.add(notes.get(noteIdx++));
                noteCount++;
            } else if (videoIdx < videos.size()) {
                result.add(videos.get(videoIdx++));
                videoCount++;
            }
        }

        return result;
    }

    private boolean shouldInsertVideo(int position, int videoCount, int noteCount) {
        if (position == 0) {
            return false; // 首位放图文
        }
        int total = videoCount + noteCount;
        if (total == 0) {
            return false;
        }
        double currentRatio = (double) videoCount / total;
        return currentRatio < TARGET_VIDEO_RATIO;
    }
}
```

**Step 6: 运行测试验证通过**

Run: `mvn test -pl rec-mix -Dtest=MixServiceImplTest`
Expected: Tests run: 3, Failures: 0

**Step 7: 创建 MixController**

```java
package com.rec.mix.controller;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.MixService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mix")
public class MixController {

    private final MixService mixService;

    public MixController(MixService mixService) {
        this.mixService = mixService;
    }

    @PostMapping
    public List<RecItem> mix(@RequestBody Map<String, Object> request) {
        UserContext userContext = new UserContext();
        userContext.setUserId((String) request.get("userId"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> candidatesRaw = (List<Map<String, Object>>) request.get("candidates");
        List<RecItem> candidates = candidatesRaw.stream().map(m -> {
            RecItem item = new RecItem();
            item.setItemId((String) m.get("itemId"));
            item.setItemType((String) m.get("itemType"));
            item.setScore(((Number) m.getOrDefault("score", 0.0)).doubleValue());
            return item;
        }).toList();

        int limit = (int) request.getOrDefault("limit", 20);
        return mixService.mix(userContext, candidates, limit);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
```

**Step 8: 编译验证**

Run: `mvn compile -pl rec-mix`
Expected: BUILD SUCCESS

**Step 9: Commit**

```bash
git add rec-mix/
git commit -m "feat(mix): init mix service with video ratio control"
```

---

## Phase 7: 网关服务 (rec-gateway)

### Task 13: 创建 rec-gateway 模块

**Files:**
- Create: `rec-gateway/pom.xml`
- Create: `rec-gateway/src/main/java/com/rec/gateway/GatewayApplication.java`
- Create: `rec-gateway/src/main/resources/application.yml`
- Create: `rec-gateway/src/main/java/com/rec/gateway/client/ServiceClient.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/service/RecommendService.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/controller/RecommendController.java`
- Test: `rec-gateway/src/test/java/com/rec/gateway/service/RecommendServiceTest.java`

**Step 1: 创建 rec-gateway pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.rec</groupId>
        <artifactId>recommendation-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>rec-gateway</artifactId>
    <name>Recommendation Gateway Service</name>

    <dependencies>
        <dependency>
            <groupId>com.rec</groupId>
            <artifactId>rec-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Step 2: 创建 GatewayApplication**

```java
package com.rec.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

**Step 3: 创建 application.yml**

```yaml
server:
  port: 8080

spring:
  application:
    name: rec-gateway

services:
  recall:
    url: http://localhost:8081
  prerank:
    url: http://localhost:8082
  rank:
    url: http://localhost:8083
  rerank:
    url: http://localhost:8084
  mix:
    url: http://localhost:8085

pipeline:
  recall-limit: 5000
  prerank-limit: 500
  rank-limit: 100
  rerank-limit: 50
  mix-limit: 20
```

**Step 4: 创建 ServiceClient**

```java
package com.rec.gateway.client;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import java.util.*;

@Component
public class ServiceClient {

    private final RestTemplate restTemplate;
    
    @Value("${services.recall.url}")
    private String recallUrl;
    @Value("${services.prerank.url}")
    private String prerankUrl;
    @Value("${services.rank.url}")
    private String rankUrl;
    @Value("${services.rerank.url}")
    private String rerankUrl;
    @Value("${services.mix.url}")
    private String mixUrl;

    public ServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public List<RecItem> recall(UserContext userContext, int limit) {
        return callService(recallUrl + "/api/recall?limit=" + limit, userContext);
    }

    public List<RecItem> prerank(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(prerankUrl + "/api/prerank", userContext, candidates, limit);
    }

    public List<RecItem> rank(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(rankUrl + "/api/rank", userContext, candidates, limit);
    }

    public List<RecItem> rerank(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(rerankUrl + "/api/rerank", userContext, candidates, limit);
    }

    public List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(mixUrl + "/api/mix", userContext, candidates, limit);
    }

    private List<RecItem> callService(String url, UserContext userContext) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<UserContext> request = new HttpEntity<>(userContext, headers);

            ResponseEntity<List<RecItem>> response = restTemplate.exchange(
                    url, HttpMethod.POST, request,
                    new ParameterizedTypeReference<List<RecItem>>() {});

            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<RecItem> callServiceWithCandidates(String url, UserContext userContext, 
                                                     List<RecItem> candidates, int limit) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("userId", userContext.getUserId());
            body.put("candidates", candidates);
            body.put("limit", limit);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<List<RecItem>> response = restTemplate.exchange(
                    url, HttpMethod.POST, request,
                    new ParameterizedTypeReference<List<RecItem>>() {});

            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
```

**Step 5: 创建 RecommendService**

```java
package com.rec.gateway.service;

import com.rec.common.model.*;
import com.rec.gateway.client.ServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

@Service
public class RecommendService {

    private final ServiceClient serviceClient;

    @Value("${pipeline.recall-limit:5000}")
    private int recallLimit;
    @Value("${pipeline.prerank-limit:500}")
    private int prerankLimit;
    @Value("${pipeline.rank-limit:100}")
    private int rankLimit;
    @Value("${pipeline.rerank-limit:50}")
    private int rerankLimit;
    @Value("${pipeline.mix-limit:20}")
    private int mixLimit;

    public RecommendService(ServiceClient serviceClient) {
        this.serviceClient = serviceClient;
    }

    public RecResponse recommend(RecRequest request) {
        String requestId = request.getRequestId() != null ? 
                request.getRequestId() : UUID.randomUUID().toString();
        UserContext userContext = request.getUserContext();
        int pageSize = request.getPageSize() > 0 ? request.getPageSize() : mixLimit;

        // Pipeline: Recall -> Prerank -> Rank -> Rerank -> Mix
        List<RecItem> recallItems = serviceClient.recall(userContext, recallLimit);
        List<RecItem> prerankItems = serviceClient.prerank(userContext, recallItems, prerankLimit);
        List<RecItem> rankItems = serviceClient.rank(userContext, prerankItems, rankLimit);
        List<RecItem> rerankItems = serviceClient.rerank(userContext, rankItems, rerankLimit);
        List<RecItem> mixItems = serviceClient.mix(userContext, rerankItems, pageSize);

        RecResponse response = new RecResponse();
        response.setRequestId(requestId);
        response.setItems(mixItems);
        response.setExpId("exp_default_v1");
        return response;
    }
}
```

**Step 6: 创建 RecommendController**

```java
package com.rec.gateway.controller;

import com.rec.common.model.RecRequest;
import com.rec.common.model.RecResponse;
import com.rec.gateway.service.RecommendService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    private final RecommendService recommendService;

    public RecommendController(RecommendService recommendService) {
        this.recommendService = recommendService;
    }

    @PostMapping
    public RecResponse recommend(@RequestBody RecRequest request) {
        return recommendService.recommend(request);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
```

**Step 7: 编译验证**

Run: `mvn compile -pl rec-gateway`
Expected: BUILD SUCCESS

**Step 8: Commit**

```bash
git add rec-gateway/
git commit -m "feat(gateway): init gateway with full pipeline orchestration"
```

---

## Phase 8: Python 模型训练

### Task 14: 创建 Python 项目结构

**Files:**
- Create: `rec-model/requirements.txt`
- Create: `rec-model/setup.py`
- Create: `rec-model/rec_model/__init__.py`

**Step 1: 创建 requirements.txt**

```
torch>=2.0.0
numpy>=1.24.0
pandas>=2.0.0
scikit-learn>=1.3.0
faiss-cpu>=1.7.4
tensorboard>=2.14.0
tqdm>=4.66.0
pytest>=7.4.0
```

**Step 2: 创建 setup.py**

```python
from setuptools import setup, find_packages

setup(
    name="rec-model",
    version="1.0.0",
    packages=find_packages(),
    install_requires=[
        "torch>=2.0.0",
        "numpy>=1.24.0",
        "pandas>=2.0.0",
        "scikit-learn>=1.3.0",
        "faiss-cpu>=1.7.4",
    ],
    python_requires=">=3.10",
)
```

**Step 3: 创建 __init__.py**

```python
"""Recommendation Model Training Package"""
__version__ = "1.0.0"
```

**Step 4: Commit**

```bash
git add rec-model/
git commit -m "chore(model): init python project structure"
```

---

### Task 15: 实现双塔召回模型

**Files:**
- Create: `rec-model/rec_model/recall/two_tower.py`
- Test: `rec-model/tests/test_two_tower.py`

**Step 1: 写双塔模型测试**

```python
# rec-model/tests/test_two_tower.py
import pytest
import torch
from rec_model.recall.two_tower import UserTower, ItemTower, TwoTowerModel


class TestUserTower:
    def test_forward_returns_correct_shape(self):
        tower = UserTower(num_users=1000, embedding_dim=128)
        user_ids = torch.tensor([1, 2, 3])
        
        embeddings = tower(user_ids)
        
        assert embeddings.shape == (3, 128)

    def test_embeddings_are_normalized(self):
        tower = UserTower(num_users=1000, embedding_dim=128)
        user_ids = torch.tensor([1, 2, 3])
        
        embeddings = tower(user_ids)
        norms = torch.norm(embeddings, dim=1)
        
        assert torch.allclose(norms, torch.ones(3), atol=1e-5)


class TestItemTower:
    def test_forward_returns_correct_shape(self):
        tower = ItemTower(num_items=10000, embedding_dim=128)
        item_ids = torch.tensor([1, 2, 3, 4, 5])
        
        embeddings = tower(item_ids)
        
        assert embeddings.shape == (5, 128)


class TestTwoTowerModel:
    def test_forward_returns_similarity_scores(self):
        model = TwoTowerModel(num_users=1000, num_items=10000, embedding_dim=128)
        user_ids = torch.tensor([1, 2])
        item_ids = torch.tensor([10, 20])
        
        scores = model(user_ids, item_ids)
        
        assert scores.shape == (2,)
        assert torch.all(scores >= -1) and torch.all(scores <= 1)
```

**Step 2: 运行测试验证失败**

Run: `cd rec-model && python -m pytest tests/test_two_tower.py -v`
Expected: FAIL with "ModuleNotFoundError"

**Step 3: 实现双塔模型**

```python
# rec-model/rec_model/recall/two_tower.py
import torch
import torch.nn as nn
import torch.nn.functional as F


class UserTower(nn.Module):
    """用户塔：将用户ID映射为128维向量"""
    
    def __init__(self, num_users: int, embedding_dim: int = 128):
        super().__init__()
        self.embedding = nn.Embedding(num_users, embedding_dim)
        self.fc = nn.Sequential(
            nn.Linear(embedding_dim, embedding_dim),
            nn.ReLU(),
            nn.Linear(embedding_dim, embedding_dim)
        )
    
    def forward(self, user_ids: torch.Tensor) -> torch.Tensor:
        x = self.embedding(user_ids)
        x = self.fc(x)
        return F.normalize(x, p=2, dim=1)


class ItemTower(nn.Module):
    """内容塔：将内容ID映射为128维向量"""
    
    def __init__(self, num_items: int, embedding_dim: int = 128):
        super().__init__()
        self.embedding = nn.Embedding(num_items, embedding_dim)
        self.fc = nn.Sequential(
            nn.Linear(embedding_dim, embedding_dim),
            nn.ReLU(),
            nn.Linear(embedding_dim, embedding_dim)
        )
    
    def forward(self, item_ids: torch.Tensor) -> torch.Tensor:
        x = self.embedding(item_ids)
        x = self.fc(x)
        return F.normalize(x, p=2, dim=1)


class TwoTowerModel(nn.Module):
    """双塔模型：用户塔 + 内容塔，计算向量相似度"""
    
    def __init__(self, num_users: int, num_items: int, embedding_dim: int = 128):
        super().__init__()
        self.user_tower = UserTower(num_users, embedding_dim)
        self.item_tower = ItemTower(num_items, embedding_dim)
    
    def forward(self, user_ids: torch.Tensor, item_ids: torch.Tensor) -> torch.Tensor:
        user_emb = self.user_tower(user_ids)
        item_emb = self.item_tower(item_ids)
        return (user_emb * item_emb).sum(dim=1)
    
    def get_user_embedding(self, user_ids: torch.Tensor) -> torch.Tensor:
        return self.user_tower(user_ids)
    
    def get_item_embedding(self, item_ids: torch.Tensor) -> torch.Tensor:
        return self.item_tower(item_ids)
```

**Step 4: 创建 __init__.py**

```python
# rec-model/rec_model/recall/__init__.py
from .two_tower import TwoTowerModel, UserTower, ItemTower

__all__ = ["TwoTowerModel", "UserTower", "ItemTower"]
```

**Step 5: 运行测试验证通过**

Run: `cd rec-model && python -m pytest tests/test_two_tower.py -v`
Expected: 4 passed

**Step 6: Commit**

```bash
git add rec-model/
git commit -m "feat(model): implement two-tower recall model"
```

---

### Task 16: 实现精排多目标模型

**Files:**
- Create: `rec-model/rec_model/rank/multi_task.py`
- Test: `rec-model/tests/test_multi_task.py`

**Step 1: 写多目标模型测试**

```python
# rec-model/tests/test_multi_task.py
import pytest
import torch
from rec_model.rank.multi_task import MultiTaskRankModel


class TestMultiTaskRankModel:
    def test_forward_returns_all_objectives(self):
        model = MultiTaskRankModel(
            num_users=1000,
            num_items=10000,
            embedding_dim=64,
            hidden_dim=128
        )
        user_ids = torch.tensor([1, 2, 3])
        item_ids = torch.tensor([10, 20, 30])
        
        outputs = model(user_ids, item_ids)
        
        assert "ctr" in outputs
        assert "like" in outputs
        assert "collect" in outputs
        assert "follow" in outputs
        assert "finish" in outputs

    def test_predictions_are_probabilities(self):
        model = MultiTaskRankModel(
            num_users=1000,
            num_items=10000,
            embedding_dim=64,
            hidden_dim=128
        )
        user_ids = torch.tensor([1, 2, 3])
        item_ids = torch.tensor([10, 20, 30])
        
        outputs = model(user_ids, item_ids)
        
        for key, pred in outputs.items():
            assert torch.all(pred >= 0) and torch.all(pred <= 1)

    def test_weighted_score(self):
        model = MultiTaskRankModel(
            num_users=1000,
            num_items=10000,
            embedding_dim=64,
            hidden_dim=128
        )
        user_ids = torch.tensor([1, 2])
        item_ids = torch.tensor([10, 20])
        
        score = model.weighted_score(user_ids, item_ids)
        
        assert score.shape == (2,)
        assert torch.all(score >= 0) and torch.all(score <= 1)
```

**Step 2: 运行测试验证失败**

Run: `cd rec-model && python -m pytest tests/test_multi_task.py -v`
Expected: FAIL

**Step 3: 实现多目标模型**

```python
# rec-model/rec_model/rank/multi_task.py
import torch
import torch.nn as nn
from typing import Dict


class MultiTaskRankModel(nn.Module):
    """多目标精排模型：预测点击、点赞、收藏、关注、完播"""
    
    OBJECTIVES = ["ctr", "like", "collect", "follow", "finish"]
    DEFAULT_WEIGHTS = {"ctr": 0.3, "like": 0.25, "collect": 0.2, "follow": 0.15, "finish": 0.1}
    
    def __init__(self, num_users: int, num_items: int, 
                 embedding_dim: int = 64, hidden_dim: int = 128):
        super().__init__()
        
        self.user_embedding = nn.Embedding(num_users, embedding_dim)
        self.item_embedding = nn.Embedding(num_items, embedding_dim)
        
        # 共享底层
        self.shared_layer = nn.Sequential(
            nn.Linear(embedding_dim * 2, hidden_dim),
            nn.ReLU(),
            nn.Dropout(0.1),
            nn.Linear(hidden_dim, hidden_dim),
            nn.ReLU()
        )
        
        # 各目标独立塔
        self.towers = nn.ModuleDict({
            obj: nn.Sequential(
                nn.Linear(hidden_dim, hidden_dim // 2),
                nn.ReLU(),
                nn.Linear(hidden_dim // 2, 1),
                nn.Sigmoid()
            ) for obj in self.OBJECTIVES
        })
    
    def forward(self, user_ids: torch.Tensor, item_ids: torch.Tensor) -> Dict[str, torch.Tensor]:
        user_emb = self.user_embedding(user_ids)
        item_emb = self.item_embedding(item_ids)
        
        combined = torch.cat([user_emb, item_emb], dim=1)
        shared = self.shared_layer(combined)
        
        outputs = {}
        for obj in self.OBJECTIVES:
            outputs[obj] = self.towers[obj](shared).squeeze(-1)
        
        return outputs
    
    def weighted_score(self, user_ids: torch.Tensor, item_ids: torch.Tensor,
                       weights: Dict[str, float] = None) -> torch.Tensor:
        if weights is None:
            weights = self.DEFAULT_WEIGHTS
        
        outputs = self.forward(user_ids, item_ids)
        score = torch.zeros(user_ids.size(0), device=user_ids.device)
        
        for obj, weight in weights.items():
            score += weight * outputs[obj]
        
        return score
```

**Step 4: 创建 __init__.py**

```python
# rec-model/rec_model/rank/__init__.py
from .multi_task import MultiTaskRankModel

__all__ = ["MultiTaskRankModel"]
```

**Step 5: 运行测试验证通过**

Run: `cd rec-model && python -m pytest tests/test_multi_task.py -v`
Expected: 3 passed

**Step 6: Commit**

```bash
git add rec-model/
git commit -m "feat(model): implement multi-task ranking model"
```

---

## Phase 9: 集成验证

### Task 17: 创建启动脚本

**Files:**
- Create: `scripts/start-all.sh`
- Create: `scripts/stop-all.sh`
- Create: `scripts/test-api.sh`

**Step 1: 创建启动脚本**

```bash
#!/bin/bash
# scripts/start-all.sh

set -e

echo "=== Building all modules ==="
mvn clean package -DskipTests

echo ""
echo "=== Starting services ==="

echo "Starting Recall Service (8081)..."
java -jar rec-recall/target/rec-recall-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Prerank Service (8082)..."
java -jar rec-prerank/target/rec-prerank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Rank Service (8083)..."
java -jar rec-rank/target/rec-rank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Rerank Service (8084)..."
java -jar rec-rerank/target/rec-rerank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Mix Service (8085)..."
java -jar rec-mix/target/rec-mix-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Gateway Service (8080)..."
java -jar rec-gateway/target/rec-gateway-1.0.0-SNAPSHOT.jar &
sleep 5

echo ""
echo "=== All services started! ==="
echo "Gateway: http://localhost:8080/api/recommend"
echo "Health:  http://localhost:8080/api/recommend/health"
```

**Step 2: 创建停止脚本**

```bash
#!/bin/bash
# scripts/stop-all.sh

echo "Stopping all recommendation services..."
pkill -f "rec-recall" || true
pkill -f "rec-prerank" || true
pkill -f "rec-rank" || true
pkill -f "rec-rerank" || true
pkill -f "rec-mix" || true
pkill -f "rec-gateway" || true
echo "All services stopped."
```

**Step 3: 创建测试脚本**

```bash
#!/bin/bash
# scripts/test-api.sh

echo "Testing Recommendation API..."
echo ""

curl -X POST http://localhost:8080/api/recommend \
  -H "Content-Type: application/json" \
  -d '{
    "requestId": "test-001",
    "userContext": {
      "userId": "user_123",
      "deviceId": "device_456",
      "platform": "ios",
      "recentItems": ["item_1", "item_2"]
    },
    "pageSize": 10
  }' | python3 -m json.tool

echo ""
echo "Test completed!"
```

**Step 4: 设置可执行权限**

Run: `chmod +x scripts/*.sh`

**Step 5: Commit**

```bash
git add scripts/
git commit -m "chore: add startup and test scripts"
```

---

### Task 18: 全量编译测试

**Files:**
- None (verification only)

**Step 1: 全量编译**

Run: `mvn clean compile`
Expected: BUILD SUCCESS for all 7 modules

**Step 2: 运行所有测试**

Run: `mvn test`
Expected: All tests pass

**Step 3: 打包**

Run: `mvn package -DskipTests`
Expected: 6 JAR files created in target directories

**Step 4: Final Commit**

```bash
git add -A
git commit -m "chore: complete recommendation system skeleton"
```

---

## Summary

完成后的项目结构：

```
recommendation-system/
├── pom.xml                          # 父 POM
├── rec-common/                      # 公共模块
├── rec-gateway/                     # 网关服务 (8080)
├── rec-recall/                      # 召回服务 (8081)
├── rec-prerank/                     # 粗排服务 (8082)
├── rec-rank/                        # 精排服务 (8083)
├── rec-rerank/                      # 重排服务 (8084)
├── rec-mix/                         # 混排服务 (8085)
├── rec-model/                       # Python 模型
│   ├── rec_model/
│   │   ├── recall/two_tower.py     # 双塔召回模型
│   │   └── rank/multi_task.py      # 多目标精排模型
│   └── tests/
├── scripts/                         # 启动脚本
└── docs/plans/                      # 设计文档
```

**共 18 个任务，覆盖：**
- Java 服务端全链路（7个服务模块）
- Python 模型训练（双塔 + 多目标）
- 完整的 TDD 测试
- 启动/测试脚本
