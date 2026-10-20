## Micronaut 5.2.2 Documentation

- [User Guide](https://docs.micronaut.io/5.2.2/guide/index.html)
- [API Reference](https://docs.micronaut.io/5.2.2/api/index.html)
- [Configuration Reference](https://docs.micronaut.io/5.2.2/guide/configurationreference.html)
- [Micronaut Guides](https://guides.micronaut.io/index.html)
---

- [Micronaut Maven Plugin documentation](https://micronaut-projects.github.io/micronaut-maven-plugin/latest/)
## Feature maven-enforcer-plugin documentation


- [https://maven.apache.org/enforcer/maven-enforcer-plugin/](https://maven.apache.org/enforcer/maven-enforcer-plugin/)


## Feature micronaut-aot documentation


- [Micronaut AOT documentation](https://micronaut-projects.github.io/micronaut-aot/latest/guide/)


## Feature serialization-jackson documentation


- [Micronaut Serialization Jackson Core documentation](https://micronaut-projects.github.io/micronaut-serialization/latest/guide/)



## Deployment

The application runs on minipc as `dziennik-service` (Java 25 JRE container, port 8092), routed by nginx at
`/dziennik/` (LAN without password, `https://wadosm.ddns.net/dziennik/` with password).

Redeploy after changes:

```bash
./deploy/deploy-minipc.sh
```

It sends the sources git knows to redmi-node, builds and tests the jar there in a JDK container (the phone's
`~/.m2` caches Maven's downloads), puts it with `deploy/Dockerfile` into `~/docker/dziennik-build/` on minipc, rebuilds
only `dziennik-service`, reloads nginx and waits for `/health`.

Set up once on minipc (already done):

- `~/docker/docker-compose.yml`: service `dziennik-service` with `/mnt/data/dziennik:/data` (Librus session) and Docker
  secrets `dziennik.yml` (MongoDB URI with host `mongodb-service`), `librus_username`, `librus_password`,
  `dziennik_google` (service account key), `slack_token` (the `slack-msg` bot token), all files in `~/.secrets/`, mode 600
- `~/docker/nginx.conf.d/routes.inc`: `location /dziennik/` proxying to `http://dziennik-service:8080/`

minipc syncs every hour and exports tests, quizzes, other information and trips to Google Calendar. The `local` profile syncs into its own
database (`dziennik_dev`) and does not export to the calendar.

Problems go to Slack (`#ai`), from minipc only. A problem is announced when it lasts long enough, then reminded at
most once a day, and its end is announced too. Which problems are open is kept in `/data/notifications.json`, so a
restart does not repeat a message.

| Problem | When | Announced after |
|---|---|---|
| `LOGIN` | Librus rejects the login | 2 runs in a row |
| `PAGE_CHANGED` | a page lacks the expected content | the first run |
| `FETCH` | any other failure while reading Librus, e.g. a timeout | 3 runs in a row |
| `CALENDAR` | the Google Calendar export fails, or some events were not saved | 3 runs in a row |

While the login fails, the page problems stay open: they can be neither seen nor ruled out.
