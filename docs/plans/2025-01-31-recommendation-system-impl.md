# 社区推荐系统全链路骨架 Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 搭建完整的推荐系统全链路骨架，包括 Gateway、Recall、Prerank、Rank、Rerank、Mix 六个服务模块，实现端到端请求流转。

**Architecture:** 采用 Maven 多模块项目结构，rec-common 作为公共依赖，各服务模块独立部署。服务间通过 gRPC 通信，对外通过 REST 接口。每个服务实现最简骨架，支持 Mock 数据跑通全链路。

**Tech Stack:** Java 17, Spring Boot 3.2, gRPC, Protocol Buffers, Maven, JUnit 5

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

### Task 2: 创建 rec-common 公共模块

**Files:**
- Create: `rec-common/pom.xml`
- Create: `rec-common/src/main/java/com/rec/common/model/RecRequest.java`
- Create: `rec-common/src/main/java/com/rec/common/model/RecResponse.java`
- Create: `rec-common/src/main/java/com/rec/common/model/RecItem.java`
- Create: `rec-common/src/main/java/com/rec/common/model/UserContext.java`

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

**Step 2: 创建 RecItem 数据模型**

```java
package com.rec.common.model;

import java.util.Map;

public class RecItem {
    private String itemId;
    private String itemType; // "note" or "video"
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

**Step 3: 创建 UserContext 数据模型**

```java
package com.rec.common.model;

import java.util.List;
import java.util.Map;

public class UserContext {
    private String userId;
    private String deviceId;
    private List<String> recentItems;
    private Map<String, Double> interestTags;
    private String platform; // "ios", "android", "web"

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

**Step 4: 创建 RecRequest 数据模型**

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

**Step 5: 创建 RecResponse 数据模型**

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

**Step 6: 编译验证**

Run: `mvn compile -pl rec-common`
Expected: BUILD SUCCESS

**Step 7: Commit**

```bash
git add rec-common/
git commit -m "feat(common): add core data models - RecItem, UserContext, RecRequest, RecResponse"
```

---

### Task 3: 创建 rec-common 服务接口定义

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
git commit -m "feat(common): add service interfaces for all pipeline stages"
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
git commit -m "feat(recall): init recall service module structure"
```

---

### Task 5: 实现召回策略接口和 Mock 实现

**Files:**
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/RecallStrategy.java`
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/HotRecallStrategy.java`
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/VectorRecallStrategy.java`
- Create: `rec-recall/src/main/java/com/rec/recall/strategy/I2IRecallStrategy.java`
- Test: `rec-recall/src/test/java/com/rec/recall/strategy/HotRecallStrategyTest.java`

**Step 1: 创建 RecallStrategy 接口**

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

**Step 2: 创建 HotRecallStrategy (Mock)**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class HotRecallStrategy implements RecallStrategy {

    @Override
    public String name() {
        return "hot";
    }

    @Override
    public List<RecItem> recall(UserContext userContext, int limit) {
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, 500); i++) {
            RecItem item = new RecItem("hot_" + i, i % 2 == 0 ? "note" : "video");
            item.setScore(1.0 - i * 0.001);
            item.setRecallSource("hot");
            items.add(item);
        }
        return items;
    }
}
```

**Step 3: 创建 VectorRecallStrategy (Mock)**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class VectorRecallStrategy implements RecallStrategy {

    @Override
    public String name() {
        return "vector";
    }

    @Override
    public List<RecItem> recall(UserContext userContext, int limit) {
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, 1500); i++) {
            RecItem item = new RecItem("vec_" + i, i % 3 == 0 ? "video" : "note");
            item.setScore(0.9 - i * 0.0005);
            item.setRecallSource("vector");
            items.add(item);
        }
        return items;
    }
}
```

**Step 4: 创建 I2IRecallStrategy (Mock)**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class I2IRecallStrategy implements RecallStrategy {

    @Override
    public String name() {
        return "i2i";
    }

    @Override
    public List<RecItem> recall(UserContext userContext, int limit) {
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, 1000); i++) {
            RecItem item = new RecItem("i2i_" + i, i % 2 == 0 ? "note" : "video");
            item.setScore(0.85 - i * 0.0006);
            item.setRecallSource("i2i");
            items.add(item);
        }
        return items;
    }
}
```

**Step 5: 创建 HotRecallStrategyTest**

```java
package com.rec.recall.strategy;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class HotRecallStrategyTest {

    @Test
    void recall_shouldReturnItemsWithCorrectSource() {
        HotRecallStrategy strategy = new HotRecallStrategy();
        UserContext context = new UserContext();
        context.setUserId("test_user");

        List<RecItem> items = strategy.recall(context, 100);

        assertFalse(items.isEmpty());
        assertEquals("hot", items.get(0).getRecallSource());
        assertTrue(items.size() <= 100);
    }

    @Test
    void name_shouldReturnHot() {
        HotRecallStrategy strategy = new HotRecallStrategy();
        assertEquals("hot", strategy.name());
    }
}
```

**Step 6: 运行测试**

Run: `mvn test -pl rec-recall`
Expected: Tests run: 2, Failures: 0

**Step 7: Commit**

```bash
git add rec-recall/
git commit -m "feat(recall): add recall strategy interface and mock implementations"
```

---

### Task 6: 实现召回服务编排

**Files:**
- Create: `rec-recall/src/main/java/com/rec/recall/service/RecallServiceImpl.java`
- Create: `rec-recall/src/main/java/com/rec/recall/controller/RecallController.java`
- Test: `rec-recall/src/test/java/com/rec/recall/service/RecallServiceImplTest.java`

**Step 1: 创建 RecallServiceImpl**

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
                        () -> strategy.recall(userContext, limit / strategies.size())))
                .collect(Collectors.toList());

        // 合并结果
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

**Step 2: 创建 RecallController**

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
}
```

**Step 3: 创建 RecallServiceImplTest**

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
        context.setUserId("test_user");

        List<RecItem> items = service.recall(context, 1000);

        assertFalse(items.isEmpty());
        assertTrue(items.size() <= 1000);
        // 验证结果包含多个来源
        boolean hasHot = items.stream().anyMatch(i -> "hot".equals(i.getRecallSource()));
        boolean hasVector = items.stream().anyMatch(i -> "vector".equals(i.getRecallSource()));
        assertTrue(hasHot || hasVector);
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

**Step 4: 运行测试**

Run: `mvn test -pl rec-recall`
Expected: Tests run: 4, Failures: 0

**Step 5: Commit**

```bash
git add rec-recall/
git commit -m "feat(recall): implement recall service orchestration with parallel execution"
```

---

## Phase 3: 粗排服务 (rec-prerank)

### Task 7: 创建 rec-prerank 模块

**Files:**
- Create: `rec-prerank/pom.xml`
- Create: `rec-prerank/src/main/java/com/rec/prerank/PrerankApplication.java`
- Create: `rec-prerank/src/main/resources/application.yml`
- Create: `rec-prerank/src/main/java/com/rec/prerank/service/PrerankServiceImpl.java`
- Create: `rec-prerank/src/main/java/com/rec/prerank/controller/PrerankController.java`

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

**Step 4: 创建 PrerankServiceImpl (轻量级打分 Mock)**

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
        // Mock: 简单的重新打分逻辑
        return candidates.stream()
                .peek(item -> {
                    double baseScore = item.getScore();
                    // 模拟粗排模型打分：基于召回分 + 随机扰动
                    double prerankScore = baseScore * 0.8 + Math.random() * 0.2;
                    item.setScore(prerankScore);
                })
                .sorted(Comparator.comparingDouble(RecItem::getScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
}
```

**Step 5: 创建 PrerankController**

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
}
```

**Step 6: 编译验证**

Run: `mvn compile -pl rec-prerank`
Expected: BUILD SUCCESS

**Step 7: Commit**

```bash
git add rec-prerank/
git commit -m "feat(prerank): init prerank service with mock scoring logic"
```

---

## Phase 4: 精排服务 (rec-rank)

### Task 8: 创建 rec-rank 模块

**Files:**
- Create: `rec-rank/pom.xml`
- Create: `rec-rank/src/main/java/com/rec/rank/RankApplication.java`
- Create: `rec-rank/src/main/resources/application.yml`
- Create: `rec-rank/src/main/java/com/rec/rank/service/RankServiceImpl.java`
- Create: `rec-rank/src/main/java/com/rec/rank/controller/RankController.java`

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

**Step 2: 创建 RankApplication**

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

**Step 3: 创建 application.yml**

```yaml
server:
  port: 8083

spring:
  application:
    name: rec-rank

rank:
  default-limit: 100
  model:
    # 后续对接 TorchServe
    endpoint: http://localhost:8085/predictions/rank_model
```

**Step 4: 创建 RankServiceImpl (多目标打分 Mock)**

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

    // 多目标权重
    private static final double W_CTR = 0.3;
    private static final double W_LIKE = 0.25;
    private static final double W_COLLECT = 0.2;
    private static final double W_FOLLOW = 0.15;
    private static final double W_FINISH = 0.1;

    @Override
    public List<RecItem> rank(UserContext userContext, List<RecItem> candidates, int limit) {
        return candidates.stream()
                .peek(item -> {
                    // Mock 多目标预估
                    double pCtr = mockPredict(item, "ctr");
                    double pLike = mockPredict(item, "like");
                    double pCollect = mockPredict(item, "collect");
                    double pFollow = mockPredict(item, "follow");
                    double pFinish = mockPredict(item, "finish");

                    // 加权融合
                    double finalScore = W_CTR * pCtr + W_LIKE * pLike + W_COLLECT * pCollect
                            + W_FOLLOW * pFollow + W_FINISH * pFinish;
                    item.setScore(finalScore);

                    // 保存各目标预估值到 features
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
        // Mock: 基于 itemId hash 生成伪随机预估值
        int hash = (item.getItemId() + target).hashCode();
        return Math.abs(hash % 1000) / 1000.0;
    }
}
```

**Step 5: 创建 RankController**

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
            item.setRecallSource((String) m.get("recallSource"));
            return item;
        }).toList();

        int limit = (int) request.getOrDefault("limit", 100);
        return rankService.rank(userContext, candidates, limit);
    }
}
```

**Step 6: 编译验证**

Run: `mvn compile -pl rec-rank`
Expected: BUILD SUCCESS

**Step 7: Commit**

```bash
git add rec-rank/
git commit -m "feat(rank): init rank service with multi-objective scoring mock"
```

---

## Phase 5: 重排服务 (rec-rerank)

### Task 9: 创建 rec-rerank 模块

**Files:**
- Create: `rec-rerank/pom.xml`
- Create: `rec-rerank/src/main/java/com/rec/rerank/RerankApplication.java`
- Create: `rec-rerank/src/main/resources/application.yml`
- Create: `rec-rerank/src/main/java/com/rec/rerank/service/RerankServiceImpl.java`
- Create: `rec-rerank/src/main/java/com/rec/rerank/diversity/DiversityScatter.java`
- Create: `rec-rerank/src/main/java/com/rec/rerank/controller/RerankController.java`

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

**Step 2: 创建 RerankApplication**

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

**Step 3: 创建 application.yml**

```yaml
server:
  port: 8084

spring:
  application:
    name: rec-rerank

rerank:
  default-limit: 50
  diversity:
    type-interval: 3      # 同类型最小间隔
    author-interval: 5    # 同作者最小间隔
```

**Step 4: 创建 DiversityScatter**

```java
package com.rec.rerank.diversity;

import com.rec.common.model.RecItem;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class DiversityScatter {

    private final int typeInterval = 3;

    public List<RecItem> scatter(List<RecItem> items) {
        if (items.size() <= typeInterval) {
            return items;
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
                // 找到合适的插入位置
                int insertPos = findInsertPosition(result, type, typeLastPosition, typeInterval);
                if (insertPos >= 0 && insertPos <= result.size()) {
                    result.add(insertPos, item);
                    updatePositions(typeLastPosition, insertPos);
                    typeLastPosition.put(type, insertPos);
                } else {
                    result.add(item);
                    typeLastPosition.put(type, result.size() - 1);
                }
            }
        }

        return result;
    }

    private int findInsertPosition(List<RecItem> result, String type,
                                   Map<String, Integer> lastPositions, int interval) {
        Integer lastPos = lastPositions.get(type);
        if (lastPos == null) {
            return result.size();
        }
        return Math.min(lastPos + interval, result.size());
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

**Step 5: 创建 RerankServiceImpl**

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
        // Step 1: 规则过滤 (Mock: 过滤低分内容)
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

**Step 6: 创建 RerankController**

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
}
```

**Step 7: 编译验证**

Run: `mvn compile -pl rec-rerank`
Expected: BUILD SUCCESS

**Step 8: Commit**

```bash
git add rec-rerank/
git commit -m "feat(rerank): init rerank service with diversity scatter"
```

---

## Phase 6: 混排服务 (rec-mix)

### Task 10: 创建 rec-mix 模块

**Files:**
- Create: `rec-mix/pom.xml`
- Create: `rec-mix/src/main/java/com/rec/mix/MixApplication.java`
- Create: `rec-mix/src/main/resources/application.yml`
- Create: `rec-mix/src/main/java/com/rec/mix/service/MixServiceImpl.java`
- Create: `rec-mix/src/main/java/com/rec/mix/controller/MixController.java`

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

**Step 2: 创建 MixApplication**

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

**Step 3: 创建 application.yml**

```yaml
server:
  port: 8085

spring:
  application:
    name: rec-mix

mix:
  default-limit: 20
  video-ratio: 0.5         # 视频占比目标
  ad-slots: [4, 9, 14]     # 广告位坑位
```

**Step 4: 创建 MixServiceImpl**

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

    private final double targetVideoRatio = 0.5;

    @Override
    public List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit) {
        // 分离图文和视频
        List<RecItem> notes = candidates.stream()
                .filter(i -> "note".equals(i.getItemType()))
                .collect(Collectors.toList());
        List<RecItem> videos = candidates.stream()
                .filter(i -> "video".equals(i.getItemType()))
                .collect(Collectors.toList());

        // 计算目标数量
        int targetVideos = (int) (limit * targetVideoRatio);
        int targetNotes = limit - targetVideos;

        // 贪心混排
        List<RecItem> result = new ArrayList<>();
        int noteIdx = 0, videoIdx = 0;
        int noteCount = 0, videoCount = 0;

        for (int i = 0; i < limit; i++) {
            boolean shouldAddVideo = shouldInsertVideo(i, videoCount, noteCount, targetVideoRatio);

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

    private boolean shouldInsertVideo(int position, int videoCount, int noteCount, double ratio) {
        if (position == 0) {
            return false; // 首位放图文
        }
        int total = videoCount + noteCount;
        if (total == 0) {
            return false;
        }
        double currentRatio = (double) videoCount / total;
        return currentRatio < ratio;
    }
}
```

**Step 5: 创建 MixController**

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
}
```

**Step 6: 编译验证**

Run: `mvn compile -pl rec-mix`
Expected: BUILD SUCCESS

**Step 7: Commit**

```bash
git add rec-mix/
git commit -m "feat(mix): init mix service with video ratio control"
```

---

## Phase 7: 网关服务 (rec-gateway)

### Task 11: 创建 rec-gateway 模块

**Files:**
- Create: `rec-gateway/pom.xml`
- Create: `rec-gateway/src/main/java/com/rec/gateway/GatewayApplication.java`
- Create: `rec-gateway/src/main/resources/application.yml`
- Create: `rec-gateway/src/main/java/com/rec/gateway/client/RecallClient.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/client/PrerankClient.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/client/RankClient.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/client/RerankClient.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/client/MixClient.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/service/RecommendService.java`
- Create: `rec-gateway/src/main/java/com/rec/gateway/controller/RecommendController.java`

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

**Step 4: 创建服务客户端基类和实现**

```java
// RecallClient.java
package com.rec.gateway.client;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import java.util.Collections;
import java.util.List;

@Component
public class RecallClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public RecallClient(RestTemplate restTemplate,
                        @Value("${services.recall.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public List<RecItem> recall(UserContext userContext, int limit) {
        try {
            String url = baseUrl + "/api/recall?limit=" + limit;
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
}
```

**Step 5: 创建其他服务客户端**

```java
// PrerankClient.java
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
public class PrerankClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public PrerankClient(RestTemplate restTemplate,
                         @Value("${services.prerank.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public List<RecItem> prerank(UserContext userContext, List<RecItem> candidates, int limit) {
        try {
            String url = baseUrl + "/api/prerank";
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

```java
// RankClient.java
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
public class RankClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public RankClient(RestTemplate restTemplate,
                      @Value("${services.rank.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public List<RecItem> rank(UserContext userContext, List<RecItem> candidates, int limit) {
        try {
            String url = baseUrl + "/api/rank";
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

```java
// RerankClient.java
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
public class RerankClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public RerankClient(RestTemplate restTemplate,
                        @Value("${services.rerank.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public List<RecItem> rerank(UserContext userContext, List<RecItem> candidates, int limit) {
        try {
            String url = baseUrl + "/api/rerank";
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

```java
// MixClient.java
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
public class MixClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public MixClient(RestTemplate restTemplate,
                     @Value("${services.mix.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit) {
        try {
            String url = baseUrl + "/api/mix";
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

**Step 6: 创建 RecommendService**

```java
package com.rec.gateway.service;

import com.rec.common.model.*;
import com.rec.gateway.client.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

@Service
public class RecommendService {

    private final RecallClient recallClient;
    private final PrerankClient prerankClient;
    private final RankClient rankClient;
    private final RerankClient rerankClient;
    private final MixClient mixClient;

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

    public RecommendService(RecallClient recallClient, PrerankClient prerankClient,
                            RankClient rankClient, RerankClient rerankClient, MixClient mixClient) {
        this.recallClient = recallClient;
        this.prerankClient = prerankClient;
        this.rankClient = rankClient;
        this.rerankClient = rerankClient;
        this.mixClient = mixClient;
    }

    public RecResponse recommend(RecRequest request) {
        String requestId = request.getRequestId() != null ? request.getRequestId() : UUID.randomUUID().toString();
        UserContext userContext = request.getUserContext();
        int pageSize = request.getPageSize() > 0 ? request.getPageSize() : mixLimit;

        // Pipeline: Recall -> Prerank -> Rank -> Rerank -> Mix
        List<RecItem> recallItems = recallClient.recall(userContext, recallLimit);
        List<RecItem> prerankItems = prerankClient.prerank(userContext, recallItems, prerankLimit);
        List<RecItem> rankItems = rankClient.rank(userContext, prerankItems, rankLimit);
        List<RecItem> rerankItems = rerankClient.rerank(userContext, rankItems, rerankLimit);
        List<RecItem> mixItems = mixClient.mix(userContext, rerankItems, pageSize);

        RecResponse response = new RecResponse();
        response.setRequestId(requestId);
        response.setItems(mixItems);
        response.setExpId("exp_default_v1");
        return response;
    }
}
```

**Step 7: 创建 RecommendController**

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

**Step 8: 编译验证**

Run: `mvn compile -pl rec-gateway`
Expected: BUILD SUCCESS

**Step 9: Commit**

```bash
git add rec-gateway/
git commit -m "feat(gateway): init gateway service with full pipeline orchestration"
```

---

## Phase 8: 全链路集成验证

### Task 12: 全量编译和启动脚本

**Files:**
- Create: `scripts/start-all.sh`
- Create: `scripts/stop-all.sh`
- Create: `scripts/test-api.sh`

**Step 1: 全量编译**

Run: `mvn clean compile`
Expected: BUILD SUCCESS for all modules

**Step 2: 创建启动脚本**

```bash
#!/bin/bash
# scripts/start-all.sh

echo "Starting Recommendation System..."

# Build all modules
mvn clean package -DskipTests

# Start services in background
echo "Starting Recall Service on port 8081..."
java -jar rec-recall/target/rec-recall-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Prerank Service on port 8082..."
java -jar rec-prerank/target/rec-prerank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Rank Service on port 8083..."
java -jar rec-rank/target/rec-rank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Rerank Service on port 8084..."
java -jar rec-rerank/target/rec-rerank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Mix Service on port 8085..."
java -jar rec-mix/target/rec-mix-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Gateway Service on port 8080..."
java -jar rec-gateway/target/rec-gateway-1.0.0-SNAPSHOT.jar &
sleep 5

echo "All services started!"
echo "Gateway available at http://localhost:8080"
```

**Step 3: 创建停止脚本**

```bash
#!/bin/bash
# scripts/stop-all.sh

echo "Stopping all services..."
pkill -f "rec-recall"
pkill -f "rec-prerank"
pkill -f "rec-rank"
pkill -f "rec-rerank"
pkill -f "rec-mix"
pkill -f "rec-gateway"
echo "All services stopped."
```

**Step 4: 创建测试脚本**

```bash
#!/bin/bash
# scripts/test-api.sh

echo "Testing Recommendation API..."

curl -X POST http://localhost:8080/api/recommend \
  -H "Content-Type: application/json" \
  -d '{
    "requestId": "test-001",
    "userContext": {
      "userId": "user_123",
      "deviceId": "device_456",
      "platform": "ios"
    },
    "pageSize": 10
  }' | jq .

echo ""
echo "Test completed!"
```

**Step 5: 设置脚本可执行权限**

Run: `chmod +x scripts/*.sh`

**Step 6: Commit**

```bash
git add scripts/
git commit -m "chore: add startup and test scripts for full pipeline"
```

---

### Task 13: 添加集成测试

**Files:**
- Create: `rec-gateway/src/test/java/com/rec/gateway/integration/PipelineIntegrationTest.java`

**Step 1: 创建集成测试**

```java
package com.rec.gateway.integration;

import com.rec.common.model.*;
import com.rec.gateway.service.RecommendService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import com.rec.gateway.client.*;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class PipelineIntegrationTest {

    @Autowired
    private RecommendService recommendService;

    @MockBean
    private RecallClient recallClient;
    @MockBean
    private PrerankClient prerankClient;
    @MockBean
    private RankClient rankClient;
    @MockBean
    private RerankClient rerankClient;
    @MockBean
    private MixClient mixClient;

    @Test
    void recommend_shouldCallAllPipelineStages() {
        // Arrange
        List<RecItem> mockItems = Arrays.asList(
                createItem("item1", "note", 0.9),
                createItem("item2", "video", 0.8)
        );

        when(recallClient.recall(any(), anyInt())).thenReturn(mockItems);
        when(prerankClient.prerank(any(), any(), anyInt())).thenReturn(mockItems);
        when(rankClient.rank(any(), any(), anyInt())).thenReturn(mockItems);
        when(rerankClient.rerank(any(), any(), anyInt())).thenReturn(mockItems);
        when(mixClient.mix(any(), any(), anyInt())).thenReturn(mockItems);

        RecRequest request = new RecRequest();
        request.setRequestId("test-001");
        UserContext context = new UserContext();
        context.setUserId("user_123");
        request.setUserContext(context);
        request.setPageSize(10);

        // Act
        RecResponse response = recommendService.recommend(request);

        // Assert
        assertNotNull(response);
        assertEquals("test-001", response.getRequestId());
        assertFalse(response.getItems().isEmpty());

        verify(recallClient).recall(any(), anyInt());
        verify(prerankClient).prerank(any(), any(), anyInt());
        verify(rankClient).rank(any(), any(), anyInt());
        verify(rerankClient).rerank(any(), any(), anyInt());
        verify(mixClient).mix(any(), any(), anyInt());
    }

    private RecItem createItem(String id, String type, double score) {
        RecItem item = new RecItem(id, type);
        item.setScore(score);
        return item;
    }
}
```

**Step 2: 运行集成测试**

Run: `mvn test -pl rec-gateway`
Expected: Tests run: X, Failures: 0

**Step 3: Commit**

```bash
git add rec-gateway/
git commit -m "test(gateway): add pipeline integration test with mocked clients"
```

---

## Summary

完成全链路骨架搭建后，项目结构如下：

```
recommendation-system/
├── pom.xml                      # 父 POM
├── rec-common/                  # 公共模块（模型 + 接口）
├── rec-gateway/                 # 网关服务 (8080)
├── rec-recall/                  # 召回服务 (8081)
├── rec-prerank/                 # 粗排服务 (8082)
├── rec-rank/                    # 精排服务 (8083)
├── rec-rerank/                  # 重排服务 (8084)
├── rec-mix/                     # 混排服务 (8085)
├── scripts/                     # 启动/停止脚本
└── docs/plans/                  # 设计文档
```

**后续迭代方向：**
1. 接入真实特征存储（Redis）
2. 接入向量检索（FAISS/Milvus）
3. 接入模型推理（TorchServe）
4. 添加 gRPC 通信
5. 添加监控和链路追踪
