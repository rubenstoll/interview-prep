# GitOps CI/CD Cheatsheet: Maven, Artifactory, OpenShift, Argo CD

Dec 9, 2026 · @Ruben Stoll

## The flow in one picture

![GitOps flow · CI push, Argo CD pull](images/gitops-process-cheatsheet.png)

Git is the single source of truth: CI only builds and publishes, then writes the new image tag into the config repo. Argo CD, running in the cluster, pulls that change and applies it.

| Repo | Contains | Written by |
| --- | --- | --- |
| App repo | Java source, `pom.xml`, `Dockerfile` | Developers |
| Config repo | Kubernetes manifests (Kustomize or Helm), Argo CD `Application`s | CI bot (dev), pull request (staging, prod) |

Core principles: declarative desired state in Git, versioned and immutable artifacts, automatic pull-based reconciliation, drift is corrected (`selfHeal`), and no one runs `oc apply` by hand.

## Maven build

CI runs a clean, reproducible Maven build on every commit and publishes one immutable, versioned artifact.

| Goal | Command | Use |
| --- | --- | --- |
| Compile + unit tests | `mvn -B clean verify` | Default CI gate (`-B` = batch mode, no colors) |
| Skip tests | `mvn -B package -DskipTests` | Only for packaging jobs, never as the gate |
| Install locally | `mvn install` | Local `~/.m2` only, not for CI |
| Deploy to Artifactory | `mvn -B deploy` | Pushes jar/war + pom to `distributionManagement` repo |
| Offline / cached | `mvn -o verify` | Uses local cache only |
| Dependency check | `mvn dependency:tree` | Debug version conflicts |
| Set version | `mvn versions:set -DnewVersion=1.4.0` | Release or CI versioning |
| Parallel build | `mvn -T 1C verify` | One thread per core |

Lifecycle order: `validate` → `compile` → `test` → `package` → `verify` → `install` → `deploy`. Running a phase runs every phase before it.

### pom.xml: publish target

```xml
<distributionManagement>
  <repository>
    <id>artifactory-releases</id>
    <url>https://artifactory.example.com/artifactory/libs-release-local</url>
  </repository>
  <snapshotRepository>
    <id>artifactory-snapshots</id>
    <url>https://artifactory.example.com/artifactory/libs-snapshot-local</url>
  </snapshotRepository>
</distributionManagement>
```

### settings.xml: mirror and credentials

The `<id>` values must match the pom. Inject secrets from CI variables, never commit them.

```xml
<settings>
  <servers>
    <server>
      <id>artifactory-releases</id>
      <username>${env.ARTIFACTORY_USER}</username>
      <password>${env.ARTIFACTORY_TOKEN}</password>
    </server>
    <server>
      <id>artifactory-snapshots</id>
      <username>${env.ARTIFACTORY_USER}</username>
      <password>${env.ARTIFACTORY_TOKEN}</password>
    </server>
  </servers>
  <mirrors>
    <mirror>
      <id>artifactory-virtual</id>
      <mirrorOf>*</mirrorOf>
      <url>https://artifactory.example.com/artifactory/maven-virtual</url>
    </mirror>
  </mirrors>
</settings>
```

### Versioning tips

- Use `-SNAPSHOT` on dev branches. Release builds use a fixed version, because Argo CD deploys immutable tags.
- CI-friendly versions: `<version>${revision}</version>` in the pom, then `mvn -Drevision=1.4.${BUILD_NUMBER} deploy`.
- Tag the image with the Git short SHA or the Maven version, never `latest`.
- Cache `~/.m2/repository` between runs to cut build time.

## Packaging in a Docker container

Package the Maven output as an OCI image that runs as a non-root user, so it starts under OpenShift's `restricted` SCC without changes.

### Multi-stage Dockerfile

```dockerfile
# ---- build stage ----
FROM registry.access.redhat.com/ubi9/openjdk-21:latest AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline          # cached layer for dependencies
COPY src ./src
RUN mvn -B -q package -DskipTests             # tests already ran in CI

# ---- runtime stage ----
FROM registry.access.redhat.com/ubi9/openjdk-21-runtime:latest
WORKDIR /deployments
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8080
USER 185
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/deployments/app.jar"]
```

If CI already built the jar with `mvn deploy`, skip the build stage: `COPY target/*.jar app.jar` into the runtime stage. The image then contains exactly the artifact stored in Artifactory.

### .dockerignore

```text
.git
target/classes
*.md
.idea
```

### Build, tag, push

| Tool | Build | Notes |
| --- | --- | --- |
| Podman | `podman build -t $IMAGE:$TAG .` | Daemonless, rootless, default on RHEL/OpenShift |
| Buildah | `buildah bud -t $IMAGE:$TAG .` | Good inside CI pods |
| Docker | `docker build -t $IMAGE:$TAG .` | Needs a daemon, avoid in cluster CI |
| Jib (Maven) | `mvn compile jib:build -Dimage=$IMAGE:$TAG` | No Dockerfile, no daemon, layered by default |
| S2I / OpenShift Build | `oc new-build --binary --name=myapp` | Builds inside the cluster |

```bash
IMAGE=artifactory.example.com/docker-dev-local/myapp
TAG=$(git rev-parse --short HEAD)
podman build -t $IMAGE:$TAG --label git.sha=$TAG .
podman push $IMAGE:$TAG
podman inspect --format '{{.Digest}}' $IMAGE:$TAG   # digest for prod pinning
```

### Container checklist

- Base image: a minimal, maintained one (UBI OpenJDK runtime, Temurin JRE, distroless). Pin the tag, rebuild regularly for CVE fixes.
- Run as non-root with a numeric `USER`. OpenShift assigns a random UID in group 0, so writable paths need `chgrp -R 0 <dir> && chmod -R g=u <dir>`.
- Listen on a port above 1024 and keep one process per container.
- Set heap by container limit: `-XX:MaxRAMPercentage=75`, never a fixed `-Xmx` that ignores the memory limit.
- Keep config and secrets out of the image. Inject them via ConfigMaps, Secrets and env vars.
- Add health endpoints (`/actuator/health/liveness` and `/readiness`) for the probes.
- Tag with the Git SHA or Maven version, one tag per build. Never deploy `latest`.
- Scan the image (Xray, Trivy) in CI before pushing to the release repo.

## Artifactory

Artifactory stores both the Maven artifacts and the container images, and promotes them between repos instead of rebuilding.

| Repo type | Example name | Purpose |
| --- | --- | --- |
| Local | `libs-release-local`, `docker-dev-local` | Your own builds |
| Remote | `maven-central-remote` | Proxy and cache of upstream |
| Virtual | `maven-virtual`, `docker-virtual` | One URL that aggregates local + remote |

### JFrog CLI (`jf`)

```bash
# one-time config (CI: use an access token)
jf config add my-art --url=https://artifactory.example.com \
  --access-token=$ART_TOKEN --interactive=false

# Maven via CLI, records build-info
jf mvnc --repo-resolve-releases=maven-virtual --repo-deploy-releases=libs-release-local
jf mvn clean deploy --build-name=myapp --build-number=$BUILD_NUMBER

# publish build-info, then promote
jf rt build-publish myapp $BUILD_NUMBER
jf rt build-promote myapp $BUILD_NUMBER libs-prod-local --status=Released

# search and download
jf rt s "libs-release-local/com/acme/myapp/*.jar"
jf rt dl "libs-release-local/com/acme/myapp/1.4.0/*.jar"
```

### Container image to Artifactory

```bash
# build with Podman or Buildah (no Docker daemon needed on OpenShift)
podman build -t artifactory.example.com/docker-dev-local/myapp:1.4.0 .
podman login artifactory.example.com -u $ART_USER -p $ART_TOKEN
podman push artifactory.example.com/docker-dev-local/myapp:1.4.0
```

### Promotion flow

- `dev-local` → `staging-local` → `prod-local`: copy or move the same digest, never rebuild.
- Attach properties for traceability, for example `git.sha`, `build.number`, `qa.status=passed`.
- Add Xray scanning on the repo and block download of artifacts with critical CVEs.
- Pin deployments to the image digest (`@sha256:...`) for full immutability.

## CI pipeline (build side)

CI never touches the cluster. Its last act is a commit to the config repo. The example uses GitLab CI; the same stages map 1:1 to Jenkins or Tekton (OpenShift Pipelines).

1. Checkout app repo
2. `mvn verify` (unit + integration tests)
3. Static analysis and dependency scan (SonarQube, Xray)
4. `mvn deploy` to Artifactory
5. Build and push container image
6. Scan image
7. Commit new image tag to the config repo

```yaml
stages: [build, image, release]

variables:
  MAVEN_OPTS: "-Dmaven.repo.local=.m2/repository"
  IMAGE: artifactory.example.com/docker-dev-local/myapp

cache:
  paths: [.m2/repository]

build:
  stage: build
  image: maven:3.9-eclipse-temurin-21
  script:
    - mvn -B -s ci_settings.xml clean deploy -Drevision=1.0.${CI_PIPELINE_IID}

image:
  stage: image
  image: quay.io/buildah/stable
  script:
    - buildah bud -t $IMAGE:$CI_COMMIT_SHORT_SHA .
    - buildah push --creds $ART_USER:$ART_TOKEN $IMAGE:$CI_COMMIT_SHORT_SHA

release:
  stage: release
  image: alpine/git
  rules:
    - if: $CI_COMMIT_BRANCH == "main"
  script:
    - git clone https://$CFG_USER:$CFG_TOKEN@git.example.com/acme/myapp-config.git
    - cd myapp-config/overlays/dev
    - kustomize edit set image myapp=$IMAGE:$CI_COMMIT_SHORT_SHA
    - git commit -am "myapp: $CI_COMMIT_SHORT_SHA" && git push
```

### Rules of thumb

- Use a Dockerfile with the Maven output copied in (for example a UBI OpenJDK base image), or Jib/S2I to build without a Dockerfile.
- Use a dedicated bot account or deploy key with write access to the config repo only.
- Promote to staging and prod by pull request on the config repo, not by pipeline.

## Config repo (desired state)

A separate Git repo holds only manifests. Every change to what runs in the cluster is a commit here.

```text
myapp-config/
├── base/
│   ├── deployment.yaml
│   ├── service.yaml
│   ├── route.yaml
│   └── kustomization.yaml
└── overlays/
    ├── dev/      kustomization.yaml  (image tag, replicas: 1)
    ├── staging/  kustomization.yaml
    └── prod/     kustomization.yaml  (image digest, replicas: 3)
```

### overlays/dev/kustomization.yaml

```yaml
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
resources:
  - ../../base
namespace: myapp-dev
images:
  - name: myapp
    newName: artifactory.example.com/docker-dev-local/myapp
    newTag: 3f9a1c2
```

### base/deployment.yaml (OpenShift friendly)

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: myapp
spec:
  replicas: 2
  selector:
    matchLabels: { app: myapp }
  template:
    metadata:
      labels: { app: myapp }
    spec:
      imagePullSecrets:
        - name: artifactory-pull
      containers:
        - name: myapp
          image: myapp
          ports: [{ containerPort: 8080 }]
          readinessProbe:
            httpGet: { path: /actuator/health/readiness, port: 8080 }
          resources:
            requests: { cpu: 200m, memory: 384Mi }
            limits: { memory: 512Mi }
```

### Kustomize vs Helm

| Need | Kustomize | Helm |
| --- | --- | --- |
| Few env differences | Best fit: overlays and patches | Overkill |
| Many parameters, reusable chart | Awkward | Best fit: `values-<env>.yaml` |
| Bump image from CI | `kustomize edit set image` | `yq -i '.image.tag="x"' values.yaml` |
| Argo CD support | Native | Native (renders with `helm template`) |

Keep secrets out of Git in plain form. Use Sealed Secrets, External Secrets Operator, or Vault with the Argo CD plugin.

## Argo CD on OpenShift

On OpenShift, install Argo CD through the **Red Hat OpenShift GitOps** operator (OperatorHub). It creates an `openshift-gitops` namespace with a ready Argo CD instance and a Route.

### Application manifest

```yaml
apiVersion: argoproj.io/v1alpha1
kind: Application
metadata:
  name: myapp-dev
  namespace: openshift-gitops
spec:
  project: default
  source:
    repoURL: https://git.example.com/acme/myapp-config.git
    targetRevision: main
    path: overlays/dev
  destination:
    server: https://kubernetes.default.svc
    namespace: myapp-dev
  syncPolicy:
    automated:
      prune: true
      selfHeal: true
    syncOptions:
      - CreateNamespace=true
```

### Allow Argo CD to manage a namespace

The default instance only manages its own namespace. Label each target namespace:

```bash
oc label namespace myapp-dev argocd.argoproj.io/managed-by=openshift-gitops
```

### Sync policy cheatsheet

| Setting | Effect | Recommended for |
| --- | --- | --- |
| `automated` | Sync on every Git change | dev, staging |
| no `automated` | Manual sync button/CLI | prod (with PR approval) |
| `prune: true` | Delete resources removed from Git | All, once trusted |
| `selfHeal: true` | Revert manual `oc edit` drift | All |
| `Replace=true` | `kubectl replace` instead of apply | Immutable fields problems |
| Sync waves (`argocd.argoproj.io/sync-wave: "1"`) | Order resources | DB before app |

### CLI

```bash
argocd login $(oc get route openshift-gitops-server -n openshift-gitops -o jsonpath='{.spec.host}') --sso
argocd app list
argocd app get myapp-dev
argocd app diff myapp-dev
argocd app sync myapp-dev
argocd app history myapp-dev
argocd app rollback myapp-dev <ID>     # needs automated sync disabled
argocd app set myapp-dev --sync-policy none
```

### Patterns

- **App of Apps / ApplicationSet**: one ApplicationSet generates an Application per environment folder or cluster.
- **Rollback = `git revert`** on the config repo. Argo CD then syncs the previous state.
- **Image automation**: Argo CD Image Updater can replace the CI commit step, writing tags back to Git.
- **RBAC and SSO**: map OpenShift groups to Argo CD roles in `spec.rbac` of the `ArgoCD` resource.
- **Notifications**: Argo CD Notifications can post sync status to Slack, Teams or email.

## Kubernetes on OpenShift: managing pods

Argo CD applies Kubernetes objects. Kubernetes controllers then keep the pods in the state those objects describe.

| Object | Role | Use for |
| --- | --- | --- |
| `Deployment` | Owns a ReplicaSet, which owns the pods. Handles rolling updates and rollback | Stateless apps (default choice) |
| `StatefulSet` | Stable pod names and per-pod storage | Databases, brokers |
| `Job` / `CronJob` | Run to completion, once or on a schedule | Migrations, batch |
| `Service` | Stable virtual IP and DNS name in front of pods | Internal traffic |
| `Route` | OpenShift ingress with TLS and a public host | External traffic |
| `ConfigMap` / `Secret` | Config and credentials injected as env vars or files | All apps |
| `HorizontalPodAutoscaler` | Scales replicas on CPU, memory or custom metrics | Variable load |
| `PodDisruptionBudget` | Minimum pods kept during node drains and upgrades | Availability |
| `ResourceQuota` / `LimitRange` | Caps per namespace and defaults per pod | Multi-tenant clusters |

Use `Deployment`, not the older OpenShift `DeploymentConfig`, which is deprecated.

### How a rollout works

1. CI bumps the image tag in the config repo and Argo CD syncs the `Deployment`.
2. The Deployment creates a new ReplicaSet with the new pod template.
3. New pods start and must pass the readiness probe before they receive traffic.
4. Old pods scale down as new ones become ready, within `maxSurge` and `maxUnavailable`.
5. A failing readiness probe stalls the rollout, and the old pods keep serving.

### Rollout strategy, probes, scaling

```yaml
spec:
  replicas: 3
  strategy:
    type: RollingUpdate
    rollingUpdate: { maxSurge: 1, maxUnavailable: 0 }   # zero-downtime
  template:
    spec:
      terminationGracePeriodSeconds: 30
      containers:
        - name: myapp
          startupProbe:   { httpGet: { path: /actuator/health/liveness,  port: 8080 }, failureThreshold: 30, periodSeconds: 5 }
          livenessProbe:  { httpGet: { path: /actuator/health/liveness,  port: 8080 }, periodSeconds: 10 }
          readinessProbe: { httpGet: { path: /actuator/health/readiness, port: 8080 }, periodSeconds: 5 }
          envFrom:
            - configMapRef: { name: myapp-config }
            - secretRef:    { name: myapp-secrets }
---
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata: { name: myapp }
spec:
  scaleTargetRef: { apiVersion: apps/v1, kind: Deployment, name: myapp }
  minReplicas: 2
  maxReplicas: 6
  metrics:
    - type: Resource
      resource: { name: cpu, target: { type: Utilization, averageUtilization: 70 } }
---
apiVersion: policy/v1
kind: PodDisruptionBudget
metadata: { name: myapp }
spec:
  minAvailable: 1
  selector: { matchLabels: { app: myapp } }
```

With an HPA in place, leave `replicas` out of the Deployment in Git, or add `ignoreDifferences` for `/spec/replicas` in the Argo CD Application. Otherwise Argo CD and the autoscaler fight over the count.

### Pod management commands

```bash
oc get pods -o wide -n myapp-dev                 # node, IP, status
oc get rs,deploy -n myapp-dev                    # ReplicaSets per revision
oc describe pod <pod>                            # events, probe results, OOM reason
oc logs <pod> --previous                         # logs of the crashed container
oc rsh <pod>                                     # shell in the pod
oc debug deploy/myapp                            # debug copy of the pod
oc scale deploy/myapp --replicas=0               # temporary; Argo CD selfHeal reverts it
oc rollout restart deploy/myapp                  # new pods, same image
oc rollout history deploy/myapp
oc adm top pods -n myapp-dev                     # CPU and memory use
oc get hpa,pdb -n myapp-dev
```

### Pod lifecycle and states

| Status | Meaning | First check |
| --- | --- | --- |
| `Pending` | Not scheduled | Quota, node capacity, PVC binding, `oc describe pod` events |
| `ContainerCreating` | Pulling image or mounting volumes | Pull secret, missing ConfigMap or Secret |
| `Running` but not `Ready` | Readiness probe failing | Probe path and port, app startup time |
| `CrashLoopBackOff` | Container keeps exiting | `oc logs --previous`, SCC and UID, memory limit |
| `Terminating` stuck | Finalizer or long shutdown | `terminationGracePeriodSeconds`, SIGTERM handling |

### Good defaults

- Set requests and limits on every container. Quotas reject pods without them.
- Run at least 2 replicas in prod, spread across nodes with `topologySpreadConstraints` or pod anti-affinity.
- Use a `startupProbe` for slow JVM starts instead of a long liveness delay.
- Handle SIGTERM and finish in-flight requests within the grace period.
- Label everything with `app.kubernetes.io/name` and `app.kubernetes.io/version` for filtering and dashboards.

## OpenShift essentials

```bash
oc login --token=$TOKEN --server=https://api.cluster.example.com:6443
oc new-project myapp-dev
oc get pods,svc,route -n myapp-dev
oc logs -f deploy/myapp
oc describe pod <pod>              # events: pull errors, probe failures
oc rollout status deploy/myapp
oc rollout undo deploy/myapp       # emergency only; Argo CD will revert drift
oc get events --sort-by=.lastTimestamp
```

### Pull secret for Artifactory

```bash
oc create secret docker-registry artifactory-pull \
  --docker-server=artifactory.example.com \
  --docker-username=$ART_USER --docker-password=$ART_TOKEN -n myapp-dev
# or link it to the service account
oc secrets link default artifactory-pull --for=pull -n myapp-dev
```

### Route (TLS)

```yaml
apiVersion: route.openshift.io/v1
kind: Route
metadata:
  name: myapp
spec:
  to: { kind: Service, name: myapp }
  port: { targetPort: 8080 }
  tls:
    termination: edge
    insecureEdgeTerminationPolicy: Redirect
```

### Security context

- The `restricted` SCC runs containers with a random non-root UID. Make files group-writable: `chgrp -R 0 /app && chmod -R g=u /app` in the Dockerfile.
- Use a base image such as UBI OpenJDK and listen on a port above 1024 (8080).
- Avoid `anyuid` or `privileged` SCCs unless a reviewed exception exists.

## Troubleshooting

| Symptom | Likely cause | Fix |
| --- | --- | --- |
| `mvn deploy` returns 401 or 403 | Server `<id>` in `settings.xml` does not match the pom, or the token lacks deploy rights | Align ids, check the Artifactory permission target |
| `409` or `Conflict` on deploy | Re-deploying a release version | Bump the version; releases are immutable |
| `ImagePullBackOff` | Missing or wrong pull secret, wrong tag, or registry untrusted | `oc describe pod`, link the secret to the service account |
| `CrashLoopBackOff`, permission denied | Image expects root or fixed UID under `restricted` SCC | Non-root `USER`, group-writable dirs |
| Pod OOMKilled | Heap larger than the memory limit | `-XX:MaxRAMPercentage=75`, raise limit |
| Argo CD `OutOfSync` forever | A controller mutates a field (replicas, annotations) | `ignoreDifferences` in the Application |
| Argo CD `Unknown` or permission error | Namespace not managed by this Argo CD instance | Add the `argocd.argoproj.io/managed-by` label |
| Argo CD repo not accessible | Missing repo credentials | Add the repo with a deploy key or token in Argo CD |
| Sync succeeded, old image runs | Mutable tag reused, no rollout triggered | Use unique tags or digests |
| Manual `oc edit` change vanishes | `selfHeal` reverted it | Change Git instead |

### Best practices

- One immutable artifact per commit, promoted through environments by digest.
- Separate app and config repos, with pull requests and approvals guarding prod.
- Protect `main` in the config repo and keep the CI bot's permissions minimal.
- Never store plain secrets in Git. Use Sealed Secrets, External Secrets or Vault.
- Use one Argo CD `Project` per team to limit repos, clusters and namespaces.
- Enable `prune` and `selfHeal` in non-prod first, then prod once trusted.
- Monitor sync status and health with Argo CD Notifications and alerts.
