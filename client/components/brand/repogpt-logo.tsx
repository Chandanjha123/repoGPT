import Image from "next/image";

import { cn } from "@/lib/utils";

export function RepoGPTLogo({
  className,
  compact = false,
}: {
  className?: string;
  compact?: boolean;
}) {
  return (
    <>
      <Image
        src="/repogpt-logo.svg"
        alt="repoGPT"
        width={217}
        height={48}
        priority
        unoptimized
        className={cn(
          "h-8 w-auto shrink-0 dark:invert",
          compact && "group-data-[collapsible=icon]:hidden",
          className,
        )}
      />
      {compact && (
        <span className="relative hidden size-8 shrink-0 overflow-hidden group-data-[collapsible=icon]:block">
          <Image
            src="/repogpt-logo.svg"
            alt=""
            width={217}
            height={48}
            priority
            unoptimized
            aria-hidden="true"
            className="absolute top-0 left-0 h-8 w-auto max-w-none dark:invert"
          />
        </span>
      )}
    </>
  );
}
