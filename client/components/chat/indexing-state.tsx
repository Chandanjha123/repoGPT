"use client";

import { AlertCircle, Loader2, RotateCcw } from "lucide-react";

import { Button } from "@/components/ui/button";
import {
  Empty,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from "@/components/ui/empty";
import { Progress } from "@/components/ui/progress";
import { getRepoProgress, useStartIndexing } from "@/hooks/use-repo";
import type { IndexStatusResponse, Repository } from "@/lib/api";

export function IndexingState({
  repo,
  status,
}: {
  repo: Repository;
  status?: IndexStatusResponse;
}) {
  const indexMutation = useStartIndexing();
  const filesProcessed = status?.filesProcessed ?? repo.filesProcessed;
  const filesTotal = status?.filesTotal ?? repo.filesTotal;
  const chunkCount = status?.chunkCount ?? repo.chunkCount;
  const progress = getRepoProgress({ filesProcessed, filesTotal });
  const indexStatus = status?.indexStatus ?? repo.indexStatus;
  const errorMessage = status?.errorMessage ?? repo.errorMessage;
  const discovering = filesTotal === 0;
  const filesComplete = filesTotal > 0 && filesProcessed >= filesTotal;
  const phaseText = discovering
    ? "Discovering indexable repository files…"
    : filesComplete
      ? "Finalizing embeddings and repository index…"
      : "Reading files and creating code chunks…";

  if (indexStatus === "FAILED") {
    return (
      <Empty className="h-full border-0">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <AlertCircle className="text-destructive" />
          </EmptyMedia>
          <EmptyTitle>Indexing failed</EmptyTitle>
          <EmptyDescription>
            {errorMessage || "Something went wrong while indexing this repository."}
          </EmptyDescription>
        </EmptyHeader>
        <Button
          onClick={() => indexMutation.mutate(repo.id)}
          disabled={indexMutation.isPending}
        >
          <RotateCcw data-icon="inline-start" />
          Retry indexing
        </Button>
      </Empty>
    );
  }

  return (
    <Empty className="h-full border-0">
      <EmptyHeader>
        <EmptyMedia variant="icon">
          <Loader2 className="animate-spin" />
        </EmptyMedia>
        <EmptyTitle>Indexing {repo.fullName}</EmptyTitle>
        <EmptyDescription>
          {phaseText}
        </EmptyDescription>
      </EmptyHeader>
      <div className="w-full max-w-sm space-y-4">
        <div className="space-y-2">
          <div className="flex items-center justify-between text-xs">
            <span className="text-muted-foreground">Files indexed</span>
            <span className="font-medium tabular-nums">
              {filesProcessed} / {filesTotal || "—"}
            </span>
          </div>
          <Progress value={discovering ? 8 : progress} />
        </div>
        <div className="flex items-center justify-between rounded-xl border bg-muted/30 px-3 py-2 text-xs">
          <span className="text-muted-foreground">Chunks created</span>
          <span className="flex items-center gap-2 font-medium tabular-nums">
            {chunkCount > 0 ? chunkCount : "0"}
            {indexStatus === "INDEXING" && (
              <Loader2 className="size-3.5 animate-spin" aria-hidden="true" />
            )}
          </span>
        </div>
        <p className="text-center text-xs text-muted-foreground">
          You can leave this page open — chat unlocks when indexing finishes.
        </p>
      </div>
    </Empty>
  );
}