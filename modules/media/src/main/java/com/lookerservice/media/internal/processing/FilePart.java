package com.lookerservice.media.internal.processing;

/** Reads a few bytes of a file that stays in the storage. */
@FunctionalInterface
public interface FilePart {

	byte[] read(long from, int length);

}
