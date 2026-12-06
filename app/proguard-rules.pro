# R8 规则
#
# 本项目未使用反射、序列化或 JNI，默认的 AndroidX / Compose 规则已足够，
# 通常不需要在此添加额外的 keep 规则。
#
# 若将来某个类在 release 包中被误删（debug 正常但 release 崩溃），
# 在这里补对应规则即可，例如：
# -keep class com.pictool.privacywatermark.SomeClass { *; }
