//
// Copyright 2012 The Android Open Source Project
//
// Manage a resource ID cache.

#define LOG_TAG "ResourceIdCache"

#include <utils/String16.h>
#include <utils/Log.h>
#include "ResourceIdCache.h"
#include <map>
using namespace std;


static size_t mHits = 0;
static size_t mMisses = 0;
static size_t mCollisions = 0;

static const size_t MAX_CACHE_ENTRIES = 1024;

struct CacheEntry {
    android::String16 package;
    android::String16 type;
    android::String16 name;
    bool onlyPublic;
    uint32_t id;

    CacheEntry() {}
    CacheEntry(const android::String16& p, const android::String16& t,
            const android::String16& n, bool op, uint32_t resId)
            : package(p), type(t), name(n), onlyPublic(op), id(resId) { }
};

static map< uint32_t, CacheEntry > mIdMap;


// djb2; reasonable choice for strings when collisions aren't particularly important
static inline uint32_t hashround(uint32_t hash, int c) {
    return ((hash << 5) + hash) + c;    /* hash * 33 + c */
}

static uint32_t hash(const android::String16& package,
        const android::String16& type,
        const android::String16& name,
        bool onlyPublic) {
    uint32_t hash = 5381;

    // treat the bool flag as the first "character"
    hash = hashround(hash, onlyPublic == true);

    // and then treat the string args as concatenated
    const char16_t* str = package.string();
    while (int c = *str++) hash = hashround(hash, c);
    str = type.string();
    while (int c = *str++) hash = hashround(hash, c);
    str = name.string();
    while (int c = *str++) hash = hashround(hash, c);

    return hash;
}

namespace android {

uint32_t ResourceIdCache::lookup(const android::String16& package,
        const android::String16& type,
        const android::String16& name,
        bool onlyPublic) {
    const uint32_t hashcode = hash(package, type, name, onlyPublic);
    map<uint32_t, CacheEntry>::iterator item = mIdMap.find(hashcode);
    if (item == mIdMap.end()) {
        // cache miss
        mMisses++;
        return 0;
    }

    // legit match?
    if ((package == (*item).second.package)
            && (type == (*item).second.type)
            && (name == (*item).second.name)
            && (onlyPublic == (*item).second.onlyPublic)) {
        mHits++;
        return (*item).second.id;
    }

    // collision
    mCollisions++;
    mIdMap.erase(hashcode);
    return 0;
}

// returns the resource ID being stored, for callsite convenience
uint32_t ResourceIdCache::store(const android::String16& package,
        const android::String16& type,
        const android::String16& name,
        bool onlyPublic,
        uint32_t resId) {
    if (mIdMap.size() < MAX_CACHE_ENTRIES) {
        const uint32_t hashcode = hash(package, type, name, onlyPublic);
        mIdMap[hashcode] = CacheEntry(package, type, name, onlyPublic, resId);
    }
    return resId;
}

void ResourceIdCache::dump() {
    printf("ResourceIdCache dump:\n");
    printf("Size: %ld\n", mIdMap.size());
    printf("Hits:   %ld\n", mHits);
    printf("Misses: %ld\n", mMisses);
    printf("(Collisions: %ld)\n", mCollisions);
}

}
