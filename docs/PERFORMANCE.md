# Performance budgets

Measure cold/warm launch, first useful frame, job-list scroll, image memory, Room query time, recomposition, API duplication, pagination, sync processing and socket reconnect. Baselines are recorded on a low-memory Android 24-class device and compact supported iPhone.

Use stable lazy-list keys, rendered-size image requests, bounded memory/disk caches, transactional database writes, indexed query fields, cancellation and lifecycle-aware flows. Avoid decorative work during startup and disable nonessential motion for reduced-motion users.

