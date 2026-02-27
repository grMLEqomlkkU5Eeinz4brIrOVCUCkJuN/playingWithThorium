# Playing with thorium

This is a github repository of me exploring the usage of the thorium framework, while learning how to use scala for a web dev project.

Prior to this my closest experience I had to working with web dev in the JVM was spring boot, JSPs and apache tomcat

This repo contains perspectives of a newbie, take everything you see here with the biggest grain of salt you can find. Some things could be outright wrong.

## Some notes:
- this project has a test suite
- REST JSON api
- I had no idea how to really make a proper error handler, similar to `@ControllerAdvice` from spring boot, so it uses a hybrid approach for custom exception classes and a centralized error handler
- The guides were not really focused on JSON, most, if not all items in the tutorial returned plaintext responses, and I decided to use jackson ObjectMapper for JSON serialization
- I used the original template from their gliter8 template, but noticed some [strange things](https://github.com/Greenfossil/thorium.g8/issues/1) with sbt
- I had to look into some armeria characteristics to understand thorium better
- Sbt + Intellij can eat a lot of CPU (i7-1255u, arch linux) at times
- I had no real idea how to use the data mapping library, so I used JSON instead
- For databases I have only worked with jdbc and hibernate, so I have no idea what I should be using in scala, so I guess that is something I would be using in a different project
- metals and mason on astronvim cannot really compare to intelliJ's native support, (things like syntax highlighting and whatnot works, but intelliJ really handles a lot of things for you and "show quick fixes" is really good)