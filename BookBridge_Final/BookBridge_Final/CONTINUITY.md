# Milestone continuity

Starting source: supplied BookBridge_TSA3. Actual BookBridge_TSA2 was then compared and its 14/30/7 day limits and PHP 5/2/10 rates restored. Active-loan caps 2/4/1 remain from TSA3. The TSA3 model already uses immutable records instead of TSA2 member subclasses. This release retains that model and adds DAO polymorphism. Global requested days remain 1-30; unavailable-before-membership-duration assessment and estimated quotes are retained through BorrowRequestGateway.

No TSA4 was supplied. Swing/JDBC was implemented during final integration at the user's request; it is not historical TSA4 evidence. Instructor acceptance of this gap and the H2 driver choice is unconfirmed.
