package server.samurai;

/** A mutation counter, independent of AttributeInstance's lazy/clamped value cache. */
public interface AttributeRevision {
 long samurai$revision();
}
