import * as React from "react";
import { cn } from "@/lib/utils";

export type SwitchProps = React.InputHTMLAttributes<HTMLInputElement>;

export const Switch = React.forwardRef<HTMLInputElement, SwitchProps>(({ className, ...props }, ref) => (
  <span className={cn("inline-flex h-5 w-9 items-center rounded-full bg-muted p-0.5", className)}>
    <input
      ref={ref}
      type="checkbox"
      className="peer sr-only"
      {...props}
    />
    <span
      className="h-4 w-4 rounded-full bg-background shadow-sm transition-transform peer-checked:translate-x-4 peer-checked:bg-primary"
      aria-hidden
    />
  </span>
));
Switch.displayName = "Switch";
