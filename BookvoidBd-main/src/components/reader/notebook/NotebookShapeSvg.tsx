/**
 * Vector SVG renderer for classroom geometric shapes (Line, Arrow, Rectangle, Circle, Triangle)
 * inside the 0..1000 normalized notebook coordinate space.
 */

import React from 'react';
import type { NormalizedRect } from '../../../types';

interface NotebookShapeSvgProps {
  rect: Pick<NormalizedRect, 'shape' | 'x' | 'y' | 'w' | 'h' | 'x1' | 'y1' | 'x2' | 'y2' | 'strokeW' | 'opacity' | 'filled'>;
  strokeHex: string;
  selected?: boolean;
  onClick?: (e: React.MouseEvent) => void;
}

export const NotebookShapeSvg: React.FC<NotebookShapeSvgProps> = ({
  rect,
  strokeHex,
  selected = false,
  onClick,
}) => {
  const shape = rect.shape;
  if (!shape) return null;

  const x = rect.x * 1000;
  const y = rect.y * 1000;
  const w = Math.max(4, rect.w * 1000);
  const h = Math.max(4, rect.h * 1000);
  const sw = Math.max(2.4, (rect.strokeW ?? 3.5) * 1.9);
  const opacity = rect.opacity ?? 1;
  const fill = rect.filled ? `${strokeHex}22` : 'none';
  const pointerClass = onClick ? 'pointer-events-auto cursor-pointer' : 'pointer-events-none';

  const commonProps = {
    stroke: strokeHex,
    strokeWidth: sw,
    strokeOpacity: opacity,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
    fill,
    onClick,
    className: pointerClass,
  };

  if (shape === 'line' || shape === 'arrow' || shape === 'double-arrow') {
    const x1 = (rect.x1 ?? rect.x) * 1000;
    const y1 = (rect.y1 ?? rect.y) * 1000;
    const x2 = (rect.x2 ?? rect.x + rect.w) * 1000;
    const y2 = (rect.y2 ?? rect.y + rect.h) * 1000;
    const angle = Math.atan2(y2 - y1, x2 - x1);
    const headLen = Math.max(18, sw * 3.8);
    const ax1 = x2 - headLen * Math.cos(angle - Math.PI / 6);
    const ay1 = y2 - headLen * Math.sin(angle - Math.PI / 6);
    const ax2 = x2 - headLen * Math.cos(angle + Math.PI / 6);
    const ay2 = y2 - headLen * Math.sin(angle + Math.PI / 6);

    return (
      <g className={pointerClass} onClick={onClick}>
        {/* Generous invisible hit area for easy selection/erasing */}
        {onClick && (
          <line
            x1={x1}
            y1={y1}
            x2={x2}
            y2={y2}
            stroke="transparent"
            strokeWidth={Math.max(24, sw * 4)}
          />
        )}
        <line x1={x1} y1={y1} x2={x2} y2={y2} {...commonProps} fill="none" />
        {(shape === 'arrow' || shape === 'double-arrow') && (
          <path
            d={`M ${ax1.toFixed(1)} ${ay1.toFixed(1)} L ${x2.toFixed(1)} ${y2.toFixed(1)} L ${ax2.toFixed(1)} ${ay2.toFixed(1)}`}
            {...commonProps}
            fill="none"
          />
        )}
        {selected && (
          <g pointerEvents="none">
            <circle cx={x1} cy={y1} r={7} fill="#FFFFFF" stroke="var(--brand)" strokeWidth={2.5} />
            <circle cx={x2} cy={y2} r={7} fill="#FFFFFF" stroke="var(--brand)" strokeWidth={2.5} />
          </g>
        )}
      </g>
    );
  }

  return (
    <g className={pointerClass} onClick={onClick}>
      {shape === 'circle' ? (
        <ellipse cx={x + w / 2} cy={y + h / 2} rx={w / 2} ry={h / 2} {...commonProps} />
      ) : shape === 'triangle' ? (
        <polygon
          points={`${(x + w / 2).toFixed(1)},${y.toFixed(1)} ${(x + w).toFixed(1)},${(y + h).toFixed(1)} ${x.toFixed(1)},${(y + h).toFixed(1)}`}
          {...commonProps}
        />
      ) : (
        <rect
          x={x}
          y={y}
          width={w}
          height={h}
          rx={shape === 'rounded-rect' ? 18 : 6}
          {...commonProps}
        />
      )}
      {selected && (
        <rect
          x={x - 6}
          y={y - 6}
          width={w + 12}
          height={h + 12}
          rx={8}
          fill="none"
          stroke="var(--brand)"
          strokeWidth={2}
          strokeDasharray="8 6"
          pointerEvents="none"
        />
      )}
    </g>
  );
};
