// The console's scratch drive "cache:", where the game keeps replays while it runs.
//
// XMountUtilityDrive formats a partition of the hard disk and puts a file system of its own, which packs what it
// writes, between that and the drive. The engine has the partition ready, in memory, but takes no file systems from a
// title, so the drive was missing. Titles with the privilege for plain drives get a link straight to the partition.
// The game gets the same here.

#include <rex/ppc/hook.h>

#include "generated/default/shift2_funcs.h"

// (whether there are two drives, format of the partition's path, partition) -> status
REX_EXTERN(sub_82B24B98);

// XMountUtilityDriveEx -> error, 0 for none
REX_HOOK_RAW(sub_82B25020) {
  constexpr u32 kPartitionPath = 0x8208B94C;  // "\Device\Harddisk0\Cache%u\"
  constexpr u32 kIsMounted = 0x8341941C;
  constexpr u32 kDiskCorrupt = 1393;
  ctx.r3.u64 = 0;
  ctx.r4.u64 = kPartitionPath;
  ctx.r5.u64 = 0;
  sub_82B24B98(ctx, base);
  const bool is_linked = ctx.r3.s32 >= 0;
  if (is_linked) REX_STORE_U32(kIsMounted, 1);
  ctx.r3.u64 = is_linked ? 0 : kDiskCorrupt;
}

// XFlushUtilityDrive's inner half -> status. The console's version wakes the thread of its packing file system and waits
// for its answer. A plain drive has no such thread, so the game's file thread waited forever, and with it every later
// file: saving never ended.
REX_HOOK_RAW(sub_82B24C38) {
  ctx.r3.u64 = 0;
}
